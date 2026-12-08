package tn.wattwise.marketplace;


import org.springframework.web.bind.annotation.*;
import jakarta.validation.Valid;
import io.swagger.v3.oas.annotations.tags.Tag;
import static tn.wattwise.marketplace.ApiModels.*;
import static org.springframework.http.HttpStatus.*;

@RestController @RequestMapping("/api/v1") @Tag(name="Conversations and messages")
public class InteractionController {
    private final InteractionService service;
    public InteractionController(InteractionService service) { this.service=service; }
    @PostMapping("/swipes") @ResponseStatus(CREATED) @Tag(name="Swipes")
    public SwipeResult swipe(@Valid @RequestBody SwipeInput input) { return service.swipe(input); }
    @GetMapping("/swipes") @Tag(name="Swipes")
    public Page<Swipe> swipes(@RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="20") int size) { return service.swipes(page,size); }
    @GetMapping("/conversations")
    public Page<Conversation> conversations(@RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="20") int size) { return service.conversations(page,size); }
    @GetMapping("/conversations/{id}") public Conversation conversation(@PathVariable long id) { return service.conversation(id); }
    @PatchMapping("/conversations/{id}/status")
    public Conversation status(@PathVariable long id,@Valid @RequestBody StatusInput input) { return service.status(id,input); }
    @GetMapping("/conversations/{id}/messages")
    public Page<Message> messages(@PathVariable long id,@RequestParam(defaultValue="0") int page,
        @RequestParam(defaultValue="20") int size) { return service.messages(id,page,size); }
    @PostMapping("/conversations/{id}/messages") @ResponseStatus(CREATED)
    public Message send(@PathVariable long id,@Valid @RequestBody MessageInput input) { return service.send(id,input); }
    @PatchMapping("/conversations/{id}/messages/{messageId}/read")
    public Message read(@PathVariable long id,@PathVariable long messageId) { return service.read(id,messageId); }
    @PostMapping("/conversations/{id}/reviews") @ResponseStatus(CREATED) @Tag(name="Reviews")
    public Review review(@PathVariable long id,@Valid @RequestBody ReviewInput input) { return service.review(id,input); }
    @PutMapping("/reviews/{id}") @Tag(name="Reviews")
    public Review editReview(@PathVariable long id,@Valid @RequestBody ReviewInput input) { return service.editReview(id,input); }
    @DeleteMapping("/reviews/{id}") @ResponseStatus(NO_CONTENT) @Tag(name="Reviews")
    public void deleteReview(@PathVariable long id) { service.deleteReview(id); }
}
