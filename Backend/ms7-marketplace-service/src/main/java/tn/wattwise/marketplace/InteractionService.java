package tn.wattwise.marketplace;


import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import static org.springframework.http.HttpStatus.*;
import static tn.wattwise.marketplace.ApiModels.*;
import static tn.wattwise.marketplace.ProfileService.offset;

@Service
@Transactional
public class InteractionService {
    private final MarketplaceRepository db;
    private final ProfileService profiles;
    public InteractionService(MarketplaceRepository db,ProfileService profiles) { this.db=db; this.profiles=profiles; }
    public SwipeResult swipe(SwipeInput in) {
        // Lock the profile first for every mutation; repeated/concurrent right swipes reuse one conversation.
        var p=profiles.profile(in.profileId(),true); profiles.available(p);
        if(Actor.id().equals(p.ownerUserId())) throw new ResponseStatusException(BAD_REQUEST,"Cannot swipe your own profile");
        Conversation conversation=null;
        if(in.direction()==SwipeDirection.RIGHT) {
            db.update("INSERT INTO conversation(customer_user_id,profile_id) VALUES (?,?) ON CONFLICT(customer_user_id,profile_id) DO NOTHING",Actor.id(),p.profileId());
            conversation=db.one(Conversation.class,"SELECT * FROM conversation WHERE customer_user_id=? AND profile_id=? FOR UPDATE",Actor.id(),p.profileId());
            if(conversation.status()==ConversationStatus.BLOCKED) throw new ResponseStatusException(CONFLICT,"Conversation is blocked");
            db.update("UPDATE conversation SET status='ACTIVE' WHERE conversation_id=?",conversation.conversationId());
            conversation=get(conversation.conversationId());
        }
        long id=db.id("INSERT INTO swipe(customer_user_id,profile_id,direction) VALUES (?,?,?) RETURNING swipe_id",Actor.id(),p.profileId(),in.direction().name());
        return new SwipeResult(db.one(Swipe.class,"SELECT * FROM swipe WHERE swipe_id=?",id),conversation);
    }
    public Page<Swipe> swipes(int page,int size) {
        return new Page<>(db.list(Swipe.class,"SELECT * FROM swipe WHERE customer_user_id=? ORDER BY swipe_id DESC LIMIT ? OFFSET ?",Actor.id(),size,offset(page,size)),page,size);
    }
    private Conversation get(long id) { return db.one(Conversation.class,"SELECT * FROM conversation WHERE conversation_id=?",id); }
    public Conversation conversation(long id) {
        var c=get(id); var p=profiles.profile(c.profileId(),false);
        if(!Actor.id().equals(c.customerUserId()) && !Actor.id().equals(p.ownerUserId()))
            throw new ResponseStatusException(FORBIDDEN,"Only conversation participants can access it");
        return c;
    }
    private Conversation locked(long id) {
        var c=conversation(id); profiles.profile(c.profileId(),true);
        return db.one(Conversation.class,"SELECT * FROM conversation WHERE conversation_id=? FOR UPDATE",id);
    }
    public Page<Conversation> conversations(int page,int size) {
        return new Page<>(db.list(Conversation.class,"""
            SELECT c.* FROM conversation c JOIN professional_profile p USING(profile_id)
            WHERE c.customer_user_id=? OR p.owner_user_id=? ORDER BY c.conversation_id DESC LIMIT ? OFFSET ?
            """,Actor.id(),Actor.id(),size,offset(page,size)),page,size);
    }
    public Conversation status(long id,StatusInput in) {
        var c=locked(id);
        if(c.status()==ConversationStatus.BLOCKED && !Actor.id().equals(c.blockedBy()))
            throw new ResponseStatusException(FORBIDDEN,"Only the participant who blocked can change the status");
        if(in.status()==ConversationStatus.ACTIVE) profiles.available(profiles.profile(c.profileId(),false));
        db.update("UPDATE conversation SET status=?,blocked_by=? WHERE conversation_id=?",in.status().name(),
            in.status()==ConversationStatus.BLOCKED ? Actor.id() : null,id);
        return conversation(id);
    }
    public Page<Message> messages(long id,int page,int size) {
        conversation(id);
        return new Page<>(db.list(Message.class,"SELECT * FROM chat_message WHERE conversation_id=? ORDER BY message_id LIMIT ? OFFSET ?",id,size,offset(page,size)),page,size);
    }
    public Message send(long id,MessageInput in) {
        var c=locked(id); profiles.available(profiles.profile(c.profileId(),false));
        if(c.status()!=ConversationStatus.ACTIVE) throw new ResponseStatusException(CONFLICT,"Conversation is not active");
        long message=db.id("INSERT INTO chat_message(conversation_id,sender_user_id,content) VALUES (?,?,?) RETURNING message_id",id,Actor.id(),in.content().strip());
        db.update("UPDATE conversation SET last_message_at=CURRENT_TIMESTAMP WHERE conversation_id=?",id);
        return db.one(Message.class,"SELECT * FROM chat_message WHERE message_id=?",message);
    }
    public Message read(long conversationId,long messageId) {
        locked(conversationId);
        var m=db.one(Message.class,"SELECT * FROM chat_message WHERE message_id=? AND conversation_id=?",messageId,conversationId);
        if(Actor.id().equals(m.senderUserId())) throw new ResponseStatusException(FORBIDDEN,"Only the recipient can mark a message read");
        db.update("UPDATE chat_message SET read_at=COALESCE(read_at,CURRENT_TIMESTAMP) WHERE message_id=?",messageId);
        return db.one(Message.class,"SELECT * FROM chat_message WHERE message_id=?",messageId);
    }
    public Review review(long conversationId,ReviewInput in) {
        var c=locked(conversationId); Actor.owner(c.customerUserId());
        long id=db.id("INSERT INTO review(conversation_id,customer_user_id,profile_id,rating,comment) VALUES (?,?,?,?,?) RETURNING review_id",
            conversationId,Actor.id(),c.profileId(),in.rating(),in.comment().strip());
        return db.one(Review.class,"SELECT * FROM review WHERE review_id=?",id);
    }
    public Review editReview(long id,ReviewInput in) {
        var review=db.one(Review.class,"SELECT * FROM review WHERE review_id=?",id); Actor.owner(review.customerUserId());
        db.update("UPDATE review SET rating=?,comment=? WHERE review_id=?",in.rating(),in.comment().strip(),id);
        return db.one(Review.class,"SELECT * FROM review WHERE review_id=?",id);
    }
    public void deleteReview(long id) {
        var review=db.one(Review.class,"SELECT * FROM review WHERE review_id=?",id); Actor.owner(review.customerUserId());
        db.update("DELETE FROM review WHERE review_id=?",id);
    }
}
