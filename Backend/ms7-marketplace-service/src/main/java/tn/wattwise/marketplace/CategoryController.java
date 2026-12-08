package tn.wattwise.marketplace;


import org.springframework.web.bind.annotation.*;
import jakarta.validation.Valid;
import io.swagger.v3.oas.annotations.tags.Tag;
import static tn.wattwise.marketplace.ApiModels.*;
import static org.springframework.http.HttpStatus.*;

@RestController @RequestMapping("/api/v1/categories") @Tag(name="Service categories")
public class CategoryController {
    private final ProfileService service;
    public CategoryController(ProfileService service) { this.service=service; }
    @GetMapping public Page<Category> list(@RequestParam(defaultValue="0") int page,
        @RequestParam(defaultValue="20") int size) { return service.categories(page,size); }
    @PostMapping @ResponseStatus(CREATED)
    public Category create(@Valid @RequestBody CategoryInput input) { return service.createCategory(input); }
    @PutMapping("/{id}")
    public Category edit(@PathVariable long id,@Valid @RequestBody CategoryInput input) { return service.editCategory(id,input); }
    @DeleteMapping("/{id}") @ResponseStatus(NO_CONTENT)
    public void delete(@PathVariable long id) { service.deleteCategory(id); }
}
