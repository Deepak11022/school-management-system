package com.school.management.repository;

import com.school.management.entity.Teacher;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface TeacherRepository extends JpaRepository<Teacher, Long> {

    Optional<Teacher> findByEmployeeId(String employeeId);

    boolean existsByEmployeeId(String employeeId);

    Optional<Teacher> findByUser_Id(Long userId);

    Optional<Teacher> findByEmail(String email);

    boolean existsByEmail(String email);

    // ---- Phase 4 additions (no renames) ----

    boolean existsByEmployeeIdAndIdNot(String employeeId, Long id);

    boolean existsByEmailAndIdNot(String email, Long id);

    @EntityGraph(attributePaths = {"sections", "subjects"})
    List<Teacher> findAllByOrderByIdAsc();

    @EntityGraph(attributePaths = {"sections", "subjects"})
    Optional<Teacher> findWithAssignmentsById(Long id);

    /** Teachers assigned to a section (teacher_sections). */
    @EntityGraph(attributePaths = {"sections", "subjects"})
    List<Teacher> findBySections_Id(Long sectionId);

    /** Teachers assigned to a subject (teacher_subjects). */
    @EntityGraph(attributePaths = {"sections", "subjects"})
    List<Teacher> findBySubjects_Id(Long subjectId);

    /** Teacher search: name / employeeId / email / active / section / subject. */
    @EntityGraph(attributePaths = {"sections", "subjects"})
    @Query("""
            SELECT t FROM Teacher t
            WHERE (:name IS NULL OR :name = '' OR
                   LOWER(t.firstName) LIKE LOWER(CONCAT('%', :name, '%')) OR
                   LOWER(t.lastName) LIKE LOWER(CONCAT('%', :name, '%')) OR
                   LOWER(CONCAT(COALESCE(t.firstName,''), ' ', COALESCE(t.lastName,''))) LIKE LOWER(CONCAT('%', :name, '%')))
              AND (:employeeId IS NULL OR :employeeId = '' OR LOWER(t.employeeId) LIKE LOWER(CONCAT('%', :employeeId, '%')))
              AND (:email IS NULL OR :email = '' OR LOWER(t.email) LIKE LOWER(CONCAT('%', :email, '%')))
              AND (:active IS NULL OR t.active = :active)
              AND (:sectionId IS NULL OR EXISTS (SELECT 1 FROM Teacher t2 JOIN t2.sections s WHERE t2.id = t.id AND s.id = :sectionId))
              AND (:subjectId IS NULL OR EXISTS (SELECT 1 FROM Teacher t3 JOIN t3.subjects sub WHERE t3.id = t.id AND sub.id = :subjectId))
            ORDER BY t.id ASC
            """)
    List<Teacher> search(@Param("name") String name,
                         @Param("employeeId") String employeeId,
                         @Param("email") String email,
                         @Param("active") Boolean active,
                         @Param("sectionId") Long sectionId,
                         @Param("subjectId") Long subjectId);

    List<Teacher> findTop5ByOrderByCreatedAtDesc();
}
