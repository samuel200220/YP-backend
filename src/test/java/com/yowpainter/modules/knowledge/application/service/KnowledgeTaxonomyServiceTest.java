package com.yowpainter.modules.knowledge.application.service;

import com.yowpainter.modules.knowledge.domain.model.KnowledgeCategory;
import com.yowpainter.modules.knowledge.domain.port.out.KnowledgeCategoryRepositoryPort;
import com.yowpainter.modules.knowledge.domain.port.out.KnowledgeSheetRepositoryPort;
import com.yowpainter.modules.knowledge.domain.port.out.KnowledgeTagRepositoryPort;
import com.yowpainter.modules.knowledge.domain.port.out.KnowledgeTechniqueRepositoryPort;
import com.yowpainter.modules.knowledge.infrastructure.adapter.in.web.dto.CategoryResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class KnowledgeTaxonomyServiceTest {

    @Mock
    private KnowledgeCategoryRepositoryPort categoryRepository;

    @Mock
    private KnowledgeTagRepositoryPort tagRepository;

    @Mock
    private KnowledgeTechniqueRepositoryPort techniqueRepository;

    @Mock
    private KnowledgeSheetRepositoryPort sheetRepository;

    private KnowledgeTaxonomyService service;

    @BeforeEach
    void setUp() {
        service = new KnowledgeTaxonomyService(categoryRepository, tagRepository, techniqueRepository, sheetRepository);
    }

    @Test
    void listCategoriesAndTreeAggregatePublishedCountsFromDescendants() {
        UUID rootId = UUID.randomUUID();
        UUID childAId = UUID.randomUUID();
        UUID childBId = UUID.randomUUID();

        KnowledgeCategory root = KnowledgeCategory.builder()
                .id(rootId).name("Peinture").slug("peinture").displayOrder(1).build();
        KnowledgeCategory childA = KnowledgeCategory.builder()
                .id(childAId).parent(root).name("Technique").slug("technique").displayOrder(1).build();
        KnowledgeCategory childB = KnowledgeCategory.builder()
                .id(childBId).parent(root).name("Pigment").slug("pigment").displayOrder(2).build();

        when(categoryRepository.findAllOrdered()).thenReturn(List.of(root, childA, childB));
        when(sheetRepository.countPublishedByCategory()).thenReturn(Map.of(
                childAId, 5L,
                childBId, 3L
        ));
        when(categoryRepository.findBySlug("peinture")).thenReturn(Optional.of(root));

        List<CategoryResponse> flat = service.listCategories();
        assertThat(flat).extracting(CategoryResponse::getSlug, CategoryResponse::getPublishedSheetCount)
                .containsExactly(
                        org.assertj.core.groups.Tuple.tuple("peinture", 8L),
                        org.assertj.core.groups.Tuple.tuple("technique", 5L),
                        org.assertj.core.groups.Tuple.tuple("pigment", 3L)
                );

        List<CategoryResponse> tree = service.getCategoryTree();
        assertThat(tree).hasSize(1);
        assertThat(tree.get(0).getPublishedSheetCount()).isEqualTo(8L);
        assertThat(tree.get(0).getChildren()).hasSize(2);

        CategoryResponse bySlug = service.getCategoryBySlug("peinture");
        assertThat(bySlug.getPublishedSheetCount()).isEqualTo(8L);
    }
}
