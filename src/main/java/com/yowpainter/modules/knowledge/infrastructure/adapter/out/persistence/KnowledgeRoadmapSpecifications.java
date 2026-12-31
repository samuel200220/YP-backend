package com.yowpainter.modules.knowledge.infrastructure.adapter.out.persistence;

import com.yowpainter.modules.knowledge.domain.model.KnowledgeRoadmap;
import com.yowpainter.modules.knowledge.domain.model.RoadmapSearchCriteria;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

final class KnowledgeRoadmapSpecifications {

    private KnowledgeRoadmapSpecifications() {
    }

    static Specification<KnowledgeRoadmap> fromCriteria(RoadmapSearchCriteria criteria) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (criteria.statuses() != null && !criteria.statuses().isEmpty()) {
                predicates.add(root.get("status").in(criteria.statuses()));
            }
            if (criteria.categoryIds() != null && !criteria.categoryIds().isEmpty()) {
                predicates.add(root.get("category").get("id").in(criteria.categoryIds()));
            }
            if (criteria.level() != null) {
                predicates.add(cb.equal(root.get("level"), criteria.level()));
            }
            if (criteria.authorId() != null) {
                predicates.add(cb.equal(root.get("authorId"), criteria.authorId()));
            }
            if (criteria.query() != null && !criteria.query().isBlank()) {
                String like = "%" + criteria.query().trim().toLowerCase(Locale.ROOT) + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("title")), like),
                        cb.like(cb.lower(root.get("summary")), like),
                        cb.like(cb.lower(root.get("audience")), like)
                ));
            }
            return cb.and(predicates.toArray(Predicate[]::new));
        };
    }
}
