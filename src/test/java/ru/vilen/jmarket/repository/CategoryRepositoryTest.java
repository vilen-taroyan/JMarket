package ru.vilen.jmarket.repository;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import ru.vilen.jmarket.TestcontainersConfiguration;
import ru.vilen.jmarket.entity.Category;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DataJpaTest
@Import(TestcontainersConfiguration.class)
@AutoConfigureTestDatabase(
        replace = AutoConfigureTestDatabase.Replace.NONE
)
class CategoryRepositoryTest {

    @Autowired
    private CategoryRepository categoryRepository;

    @Test
    void existsByNameIgnoreCase_shouldFindCategoryRegardlessOfCase() {
        assertThat(categoryRepository.existsByNameIgnoreCase("одежда")).isTrue();
        assertThat(categoryRepository.existsByNameIgnoreCase("ОДЕЖДА")).isTrue();
        assertThat(categoryRepository.existsByNameIgnoreCase("Хобби")).isFalse();
    }

    @Test
    void existsByNameIgnoreCaseAndIdNot_shouldIgnoreCategoryItself() {
        Long clothesId = categoryRepository.findByName("Одежда")
                .orElseThrow()
                .getId();

        assertThat(categoryRepository.existsByNameIgnoreCaseAndIdNot("одежда", clothesId))
                .isFalse();
        assertThat(categoryRepository.existsByNameIgnoreCaseAndIdNot("одежда", clothesId + 100))
                .isTrue();
    }

    @Test
    void save_shouldBeRejectedByDatabase_whenNameDiffersOnlyByCase() {
        Category duplicate = new Category();
        duplicate.setName("одежда");

        assertThatThrownBy(() -> categoryRepository.saveAndFlush(duplicate))
                .isInstanceOf(DataIntegrityViolationException.class);
    }
}
