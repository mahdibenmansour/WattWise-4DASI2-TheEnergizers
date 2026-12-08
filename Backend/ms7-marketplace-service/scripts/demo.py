"""Create a full demo using the running local API. Requires only Python 3."""
import base64
import json
import os
import urllib.error
import urllib.request
from uuid import uuid4

BASE = os.environ.get("MARKETPLACE_URL", "http://localhost:8087").rstrip("/")
PASSWORD = os.environ.get("LOCAL_DEMO_PASSWORD", "demo12345")


def request(user, method, path, body=None):
    auth = base64.b64encode(f"{user}:{PASSWORD}".encode()).decode()
    data = None if body is None else json.dumps(body).encode()
    req = urllib.request.Request(BASE + "/api/v1" + path, data=data, method=method,
                                 headers={"Authorization": "Basic " + auth,
                                          "Content-Type": "application/json"})
    try:
        with urllib.request.urlopen(req, timeout=15) as response:
            content = response.read()
            return json.loads(content) if content else None
    except urllib.error.HTTPError as error:
        raise RuntimeError(f"{method} {path}: HTTP {error.code}: {error.read().decode()}") from error


def main():
    suffix = uuid4().hex[:8]
    category = request("admin", "POST", "/categories",
                       {"name": "Electrical demo " + suffix, "description": "Home wiring and repairs"})
    profile = request("professional", "POST", "/profiles", {
        "name": "Tunis Electrician " + suffix, "type": "ELECTRICIAN",
        "description": "Electrical repairs and solar wiring", "phone": "+216 20123456",
        "city": "Tunis", "governorate": "Tunis", "latitude": 36.8,
        "longitude": 10.18, "serviceRadiusKm": 25, "categoryIds": [category["categoryId"]]
    })["profile"]["profileId"]
    request("professional", "POST", f"/profiles/{profile}/photos",
            {"imageUrl": "https://example.com/work.jpg", "position": 0})
    request("admin", "POST", f"/admin/profiles/{profile}/verifications",
            {"decision": "APPROVED", "reason": "Demo documents checked"})
    result = request("customer", "POST", "/swipes", {"profileId": profile, "direction": "RIGHT"})
    conversation = result["conversation"]["conversationId"]
    path = f"/conversations/{conversation}"
    message = request("customer", "POST", path + "/messages", {"content": "Can you repair my wiring?"})
    request("professional", "PATCH", path + f"/messages/{message['messageId']}/read")
    request("professional", "POST", path + "/messages", {"content": "Yes, please send more details."})
    request("customer", "POST", path + "/reviews", {"rating": 5, "comment": "Great service!"})
    reputation = request("customer", "GET", f"/profiles/{profile}/reputation")
    if reputation["reviewCount"] != 1 or reputation["averageRating"] != 5:
        raise RuntimeError("Unexpected reputation: " + str(reputation))
    print(f"Demo complete. Profile {profile}, conversation {conversation}.")
    print(f"Reputation: {reputation}. Open {BASE}/docs to explore the saved records.")


if __name__ == "__main__":
    main()
