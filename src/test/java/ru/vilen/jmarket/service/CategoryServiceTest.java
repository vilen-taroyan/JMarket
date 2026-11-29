package ru.vilen.jmarket.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Sort;
import ru.vilen.jmarket.dto.CategoryRequest;
import ru.vilen.jmarket.dto.CategoryResponse;
import ru.vilen.jmarket.entity.Category;
import ru.vilen.jmarket.exception.CategoryAlreadyExistsException;
import ru.vilen.jmarket.exception.CategoryNotFoundException;
import ru.vilen.jmarket.repository.CategoryRepository;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CategoryServiceTest {

    @InjectMocks
    private CategoryService categoryService;

    @Mock
    private CategoryRepository categoryRepository;

    @Test
    void findAll_shouldReturnCategoriesSortedByName() {
        when(categoryRepository.findAll(Sort.by("name"))).thenReturn(List.of(
                new Category(2L, "Транспорт"),
                new Category(1L, "Электроника")
        ));

        List<CategoryResponse> actual = categoryService.findAll();

        assertThat(actual).containsExactly(
                new CategoryResponse(2L, "Транспорт"),
                new CategoryResponse(1L, "Электроника")
        );

        verify(categoryRepository).findAll(Sort.by("name"));
    }

    @Test
    void create_shouldSaveTrimmedName_whenNameIsUnique() {
        when(categoryRepository.existsByNameIgnoreCase("Хобби"))
                .thenReturn(false);
        when(categoryRepository.save(any(Category.class)))
                .thenReturn(new Category(6L, "Хобби"));

        CategoryResponse actual = categoryService.create(new CategoryRequest("  Хобби  "));

        assertThat(actual).isEqualTo(new CategoryResponse(6L, "Хобби"));

        ArgumentCaptor<Category> captor = ArgumentCaptor.forClass(Category.class);
        verify(categoryRepository).save(captor.capture());
        assertThat(captor.getValue().getName()).isEqualTo("Хобби");
    }

    @Test
    void create_shouldThrowCategoryAlreadyExistsException_whenNameExistsIgnoringCase() {
        when(categoryRepository.existsByNameIgnoreCase("одежда"))
                .thenReturn(true);

        assertThatThrownBy(() -> categoryService.create(new CategoryRequest("одежда")))
                .isInstanceOf(CategoryAlreadyExistsException.class)
                .hasMessage("Category with name одежда already exists");

        verify(categoryRepository, never()).save(any(Category.class));
    }

    @Test
    void update_shouldRenameCategory_whenNewNameIsUnique() {
        Category category = new Category(1L, "Электроника");

        when(categoryRepository.findById(1L))
                .thenReturn(Optional.of(category));
        when(categoryRepository.existsByNameIgnoreCaseAndIdNot("Техника", 1L))
                .thenReturn(false);

        CategoryResponse actual = categoryService.update(1L, new CategoryRequest("Техника"));

        assertThat(actual).isEqualTo(new CategoryResponse(1L, "Техника"));
        assertThat(category.getName()).isEqualTo("Техника");
    }

    @Test
    void update_shouldThrowCategoryNotFoundException_whenCategoryDoesNotExist() {
        when(categoryRepository.findById(999L))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> categoryService.update(999L, new CategoryRequest("Техника")))
                .isInstanceOf(CategoryNotFoundException.class)
                .hasMessage("Category with ID 999 not found");
    }

    @Test
    void update_shouldThrowCategoryAlreadyExistsException_whenAnotherCategoryHasSameName() {
        Category category = new Category(1L, "Электроника");

        when(categoryRepository.findById(1L))
                .thenReturn(Optional.of(category));
        when(categoryRepository.existsByNameIgnoreCaseAndIdNot("Транспорт", 1L))
                .thenReturn(true);

        assertThatThrownBy(() -> categoryService.update(1L, new CategoryRequest("Транспорт")))
                .isInstanceOf(CategoryAlreadyExistsException.class);

        assertThat(category.getName()).isEqualTo("Электроника");
    }
}
