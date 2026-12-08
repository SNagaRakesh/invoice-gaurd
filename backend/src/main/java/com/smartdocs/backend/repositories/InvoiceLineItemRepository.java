package com.smartdocs.backend.repositories;

import com.smartdocs.backend.entities.InvoiceLineItems;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface InvoiceLineItemRepository extends JpaRepository<InvoiceLineItems, Integer> {
}
