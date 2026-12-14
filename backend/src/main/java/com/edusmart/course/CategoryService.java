package com.edusmart.course;

import com.edusmart.common.Exceptions.ConflictException;
import com.edusmart.common.Exceptions.NotFoundException;
import com.edusmart.course.CourseDtos.CategoryDto;
import com.edusmart.course.CourseDtos.CategoryRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.text.Normalizer;
import java.util.List;

@Service
@RequiredArgsConstructor
public class CategoryService {
    private final CourseCategoryRepository repo;

    @Transactional(readOnly = true)
    public List<CategoryDto> all() {
        return repo.findAll(Sort.by("name")).stream().map(CategoryDto::from).toList();
    }

    @Transactional
    public CategoryDto create(CategoryRequest req) {
        if (repo.existsByNameIgnoreCase(req.name().trim())) {
            throw new ConflictException("A category with this name already exists");
        }
        CourseCategory c = new CourseCategory();
        apply(c, req);
        return CategoryDto.from(repo.save(c));
    }

    @Transactional
    public CategoryDto update(Long id, CategoryRequest req) {
        CourseCategory c = repo.findById(id).orElseThrow(() -> new NotFoundException("Category not found"));
        apply(c, req);
        return CategoryDto.from(c);
    }

    /** Courses of a deleted category keep existing with category = NULL (ON DELETE SET NULL). */
    @Transactional
    public void delete(Long id) {
        if (!repo.existsById(id)) {
            throw new NotFoundException("Category not found");
        }
        repo.deleteById(id);
    }

    private void apply(CourseCategory c, CategoryRequest req) {
        c.setName(req.name().trim());
        c.setSlug(slugify(req.name()));
        c.setDescription(req.description());
    }

    static String slugify(String s) {
        String ascii = Normalizer.normalize(s, Normalizer.Form.NFD).replaceAll("\\p{M}", "");
        return ascii.toLowerCase().replaceAll("[^a-z0-9]+", "-").replaceAll("(^-|-$)", "");
    }
}
