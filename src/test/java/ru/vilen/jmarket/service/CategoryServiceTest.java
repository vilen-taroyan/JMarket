package ru.vilen.jmarket.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Sort;
import ru.vilen.jmarket.dto.CategoryResponse;
import ru.vilen.jmarket.entity.Category;
import ru.vilen.jmarket.repository.CategoryRepository;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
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
}
