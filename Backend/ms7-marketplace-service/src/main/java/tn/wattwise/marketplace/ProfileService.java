package tn.wattwise.marketplace;


import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import static org.springframework.http.HttpStatus.*;
import static tn.wattwise.marketplace.ApiModels.*;

@Service
@Transactional
public class ProfileService {
    private final MarketplaceRepository db;
    public ProfileService(MarketplaceRepository db) { this.db = db; }
    public static int offset(int page, int size) {
        if(page < 0 || page > 100000 || size < 1 || size > 100)
            throw new ResponseStatusException(BAD_REQUEST, "page must be 0..100000 and size 1..100");
        return page * size;
    }
    Profile profile(long id, boolean lock) {
        return db.one(Profile.class, "SELECT * FROM professional_profile WHERE profile_id=?" + (lock ? " FOR UPDATE" : ""), id);
    }
    Profile visible(long id) {
        var p = profile(id, false);
        if ((p.archived() || p.status()!=VerificationStatus.APPROVED) && !Actor.admin() && !Actor.id().equals(p.ownerUserId()))
            throw new ResponseStatusException(NOT_FOUND, "Profile not found");
        return p;
    }
    Profile editable(long id) {
        var p = profile(id, true); Actor.owner(p.ownerUserId());
        if (p.archived()) throw new ResponseStatusException(CONFLICT, "Profile is archived");
        return p;
    }
    void available(Profile p) {
        if (p.archived() || p.status()!=VerificationStatus.APPROVED)
            throw new ResponseStatusException(CONFLICT, "Professional must have an approved, active profile");
    }
    public Page<Profile> search(String q, String city, String governorate, Long categoryId, ProfessionalType type, int page, int size) {
        var args = new ArrayList<Object>();
        String sql = "SELECT p.* FROM professional_profile p WHERE NOT p.archived AND p.status='APPROVED'";
        if(q!=null && !q.isBlank()) { sql += " AND (p.name ILIKE ? OR p.description ILIKE ?)"; args.add("%"+q+"%"); args.add("%"+q+"%"); }
        if(city!=null) { sql += " AND lower(p.city)=lower(?)"; args.add(city); }
        if(governorate!=null) { sql += " AND lower(p.governorate)=lower(?)"; args.add(governorate); }
        if(type!=null) { sql += " AND p.type=?"; args.add(type.name()); }
        if(categoryId!=null) { sql += " AND EXISTS (SELECT 1 FROM profile_category c WHERE c.profile_id=p.profile_id AND c.category_id=?)"; args.add(categoryId); }
        sql += " ORDER BY p.profile_id LIMIT ? OFFSET ?"; args.add(size); args.add(offset(page,size));
        return new Page<>(db.list(Profile.class,sql,args.toArray()),page,size);
    }
    public Page<Profile> mine(int page,int size) {
        return new Page<>(db.list(Profile.class,"SELECT * FROM professional_profile WHERE owner_user_id=? ORDER BY profile_id LIMIT ? OFFSET ?",
            Actor.id(),size,offset(page,size)),page,size);
    }
    public Page<Profile> moderation(VerificationStatus status,int page,int size) {
        Actor.requireAdmin();
        return new Page<>(db.list(Profile.class,"SELECT * FROM professional_profile WHERE status=? AND NOT archived ORDER BY profile_id LIMIT ? OFFSET ?",
            status.name(),size,offset(page,size)),page,size);
    }
    public ProfileDetail detail(long id) {
        var p=visible(id);
        return new ProfileDetail(p, db.list(Category.class,"SELECT c.* FROM service_category c JOIN profile_category pc USING(category_id) WHERE pc.profile_id=? ORDER BY c.category_id",id),
            db.list(Photo.class,"SELECT * FROM profile_photo WHERE profile_id=? ORDER BY position",id), reputation(id));
    }
    private void categories(long id, Set<Long> ids) {
        for(long categoryId:ids) db.one(Category.class,"SELECT * FROM service_category WHERE category_id=?",categoryId);
        db.update("DELETE FROM profile_category WHERE profile_id=?",id);
        for(long categoryId:ids) db.update("INSERT INTO profile_category(profile_id,category_id) VALUES (?,?)",id,categoryId);
    }
    public ProfileDetail create(ProfileInput in) {
        long id=db.id("""
            INSERT INTO professional_profile(owner_user_id,name,type,description,phone,city,governorate,latitude,longitude,service_radius_km)
            VALUES (?,?,?,?,?,?,?,?,?,?) RETURNING profile_id
            """,Actor.id(),in.name().strip(),in.type().name(),in.description().strip(),in.phone().strip(),in.city().strip(),in.governorate().strip(),in.latitude(),in.longitude(),in.serviceRadiusKm());
        categories(id,in.categoryIds()); return detail(id);
    }
    public ProfileDetail edit(long id,ProfileInput in) {
        editable(id);
        db.update("""
            UPDATE professional_profile SET name=?,type=?,description=?,phone=?,city=?,governorate=?,latitude=?,longitude=?,service_radius_km=? WHERE profile_id=?
            """,in.name().strip(),in.type().name(),in.description().strip(),in.phone().strip(),in.city().strip(),in.governorate().strip(),in.latitude(),in.longitude(),in.serviceRadiusKm(),id);
        categories(id,in.categoryIds()); pending(id); return detail(id);
    }
    private void pending(long id) {
        db.update("UPDATE professional_profile SET status='PENDING' WHERE profile_id=? AND status<>'SUSPENDED'",id);
    }
    public void archive(long id) {
        editable(id); db.update("UPDATE professional_profile SET archived=TRUE WHERE profile_id=?",id);
    }
    public Photo addPhoto(long id,PhotoInput in) {
        editable(id);
        long photo=db.id("INSERT INTO profile_photo(profile_id,image_url,position) VALUES (?,?,?) RETURNING photo_id",id,in.imageUrl(),in.position());
        pending(id); return db.one(Photo.class,"SELECT * FROM profile_photo WHERE photo_id=?",photo);
    }
    public void removePhoto(long id,long photoId) {
        editable(id);
        if(db.update("DELETE FROM profile_photo WHERE photo_id=? AND profile_id=?",photoId,id)==0)
            throw new ResponseStatusException(NOT_FOUND,"Photo not found");
        pending(id);
    }
    public Verification verify(long id,VerificationInput in) {
        Actor.requireAdmin(); var p=profile(id,true);
        if(p.archived()) throw new ResponseStatusException(CONFLICT,"Profile is archived");
        if(Actor.id().equals(p.ownerUserId())) throw new ResponseStatusException(FORBIDDEN,"Cannot verify your own profile");
        if(in.decision()==VerificationStatus.PENDING) throw new ResponseStatusException(BAD_REQUEST,"Choose APPROVED, REJECTED or SUSPENDED");
        db.update("UPDATE professional_profile SET status=? WHERE profile_id=?",in.decision().name(),id);
        long record=db.id("INSERT INTO verification_record(profile_id,admin_user_id,decision,reason) VALUES (?,?,?,?) RETURNING verification_id",
            id,Actor.id(),in.decision().name(),in.reason().strip());
        return db.one(Verification.class,"SELECT * FROM verification_record WHERE verification_id=?",record);
    }
    public Page<Verification> history(long id,int page,int size) {
        var p=profile(id,false); if(!Actor.admin()) Actor.owner(p.ownerUserId());
        return new Page<>(db.list(Verification.class,"SELECT * FROM verification_record WHERE profile_id=? ORDER BY verification_id DESC LIMIT ? OFFSET ?",id,size,offset(page,size)),page,size);
    }
    public Page<Category> categories(int page,int size) {
        return new Page<>(db.list(Category.class,"SELECT * FROM service_category ORDER BY category_id LIMIT ? OFFSET ?",size,offset(page,size)),page,size);
    }
    public Category createCategory(CategoryInput in) {
        Actor.requireAdmin(); long id=db.id("INSERT INTO service_category(name,description) VALUES (?,?) RETURNING category_id",in.name().strip(),in.description().strip());
        return db.one(Category.class,"SELECT * FROM service_category WHERE category_id=?",id);
    }
    public Category editCategory(long id,CategoryInput in) {
        Actor.requireAdmin();
        if(db.update("UPDATE service_category SET name=?,description=? WHERE category_id=?",in.name().strip(),in.description().strip(),id)==0)
            throw new ResponseStatusException(NOT_FOUND,"Category not found");
        return db.one(Category.class,"SELECT * FROM service_category WHERE category_id=?",id);
    }
    public void deleteCategory(long id) {
        Actor.requireAdmin();
        if(db.update("DELETE FROM service_category WHERE category_id=?",id)==0) throw new ResponseStatusException(NOT_FOUND,"Category not found");
    }
    public Reputation reputation(long id) {
        visible(id);
        return db.one(Reputation.class,"SELECT count(*) AS review_count,coalesce(avg(rating),0) AS average_rating FROM review WHERE profile_id=?",id);
    }
    public Page<Review> reviews(long id,int page,int size) {
        visible(id);
        return new Page<>(db.list(Review.class,"SELECT * FROM review WHERE profile_id=? ORDER BY review_id DESC LIMIT ? OFFSET ?",id,size,offset(page,size)),page,size);
    }
}
