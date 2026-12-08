package tn.wattwise.marketplace;


import org.springframework.web.bind.annotation.*;
import jakarta.validation.Valid;
import io.swagger.v3.oas.annotations.tags.Tag;
import static tn.wattwise.marketplace.ApiModels.*;
import static org.springframework.http.HttpStatus.*;

@RestController
@RequestMapping("/api/v1")
@Tag(name="Professional profiles")
public class ProfileController {
    private final ProfileService service;
    public ProfileController(ProfileService service) { this.service=service; }
    @GetMapping("/profiles")
    public Page<Profile> search(@RequestParam(required=false) String q, @RequestParam(required=false) String city,
        @RequestParam(required=false) String governorate, @RequestParam(required=false) Long categoryId,
        @RequestParam(required=false) ProfessionalType type, @RequestParam(defaultValue="0") int page,
        @RequestParam(defaultValue="20") int size) { return service.search(q,city,governorate,categoryId,type,page,size); }
    @GetMapping("/profiles/mine")
    public Page<Profile> mine(@RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="20") int size) { return service.mine(page,size); }
    @GetMapping("/profiles/{id}") public ProfileDetail detail(@PathVariable long id) { return service.detail(id); }
    @PostMapping("/profiles") @ResponseStatus(CREATED)
    public ProfileDetail create(@Valid @RequestBody ProfileInput input) { return service.create(input); }
    @PutMapping("/profiles/{id}")
    public ProfileDetail edit(@PathVariable long id,@Valid @RequestBody ProfileInput input) { return service.edit(id,input); }
    @DeleteMapping("/profiles/{id}") @ResponseStatus(NO_CONTENT)
    public void archive(@PathVariable long id) { service.archive(id); }
    @PostMapping("/profiles/{id}/photos") @ResponseStatus(CREATED)
    public Photo photo(@PathVariable long id,@Valid @RequestBody PhotoInput input) { return service.addPhoto(id,input); }
    @DeleteMapping("/profiles/{id}/photos/{photoId}") @ResponseStatus(NO_CONTENT)
    public void deletePhoto(@PathVariable long id,@PathVariable long photoId) { service.removePhoto(id,photoId); }
    @GetMapping("/profiles/{id}/verification-history")
    public Page<Verification> history(@PathVariable long id,@RequestParam(defaultValue="0") int page,
        @RequestParam(defaultValue="20") int size) { return service.history(id,page,size); }
    @GetMapping("/admin/profiles") @Tag(name="Administration")
    public Page<Profile> pending(@RequestParam(defaultValue="PENDING") VerificationStatus status,
        @RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="20") int size) { return service.moderation(status,page,size); }
    @PostMapping("/admin/profiles/{id}/verifications") @ResponseStatus(CREATED) @Tag(name="Administration")
    public Verification verify(@PathVariable long id,@Valid @RequestBody VerificationInput input) { return service.verify(id,input); }
    @GetMapping("/profiles/{id}/reviews") @Tag(name="Reviews")
    public Page<Review> reviews(@PathVariable long id,@RequestParam(defaultValue="0") int page,
        @RequestParam(defaultValue="20") int size) { return service.reviews(id,page,size); }
    @GetMapping("/profiles/{id}/reputation") @Tag(name="Reviews")
    public Reputation reputation(@PathVariable long id) { return service.reputation(id); }
}
