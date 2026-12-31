package com.yowpainter.modules.knowledge.infrastructure.adapter.out.persistence;

import com.yowpainter.modules.knowledge.domain.model.KnowledgeSheet;
import com.yowpainter.modules.knowledge.domain.model.KnowledgeTag;
import com.yowpainter.modules.knowledge.domain.model.SheetSearchCriteria;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Subquery;
import org.springframework.data.jpa.domain.Specification;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

final class KnowledgeSheetSpecifications {

    private KnowledgeSheetSpecifications() {
    }

    static Specification<KnowledgeSheet> fromCriteria(SheetSearchCriteria criteria) {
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
            if (criteria.tagSlug() != null && !criteria.tagSlug().isBlank()) {
                Subquery<java.util.UUID> sub = query.subquery(java.util.UUID.class);
                var subRoot = sub.from(KnowledgeSheet.class);
                Join<KnowledgeSheet, KnowledgeTag> tags = subRoot.join("tags");
                sub.select(subRoot.get("id"))
                        .where(cb.equal(tags.get("slug"), criteria.tagSlug().trim().toLowerCase(Locale.ROOT)));
                predicates.add(root.get("id").in(sub));
            }
            if (criteria.query() != null && !criteria.query().isBlank()) {
                String like = "%" + criteria.query().trim().toLowerCase(Locale.ROOT) + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("title")), like),
                        cb.like(cb.lower(root.get("question")), like),
                        cb.like(cb.lower(root.get("summary")), like),
                        cb.like(cb.lower(root.get("tool")), like)
                ));
            }
            return cb.and(predicates.toArray(Predicate[]::new));
        };
    }
}
