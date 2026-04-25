package ru.docflow.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.docflow.entity.Document;

import java.util.UUID;

public interface DocumentRepository extends JpaRepository<Document, UUID> {
}
