package cn.saiji.web;

import cn.saiji.entity.Category;
import cn.saiji.repo.CategoryRepo;
import java.util.List;
import java.util.stream.Collectors;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class CategoriesController {

  private final CategoryRepo categories;

  public CategoriesController(CategoryRepo categories) {
    this.categories = categories;
  }

  @GetMapping("/categories")
  public List<Category> findAll() {
    return categories.findAll().stream()
        .filter(c -> Boolean.TRUE.equals(c.getVisible()))
        .sorted(java.util.Comparator.comparing(Category::getType).thenComparing(Category::getSort))
        .collect(Collectors.toList());
  }
}
