package com.school.management.service;

import com.school.management.dto.AssignSectionsRequest;
import com.school.management.dto.AssignSubjectsRequest;
import com.school.management.dto.TeacherRequest;
import com.school.management.dto.TeacherResponse;
import com.school.management.entity.Section;
import com.school.management.entity.Subject;
import com.school.management.entity.Teacher;
import com.school.management.entity.User;
import com.school.management.exception.DuplicateResourceException;
import com.school.management.exception.ResourceNotFoundException;
import com.school.management.repository.RoleRepository;
import com.school.management.repository.SectionRepository;
import com.school.management.repository.SubjectRepository;
import com.school.management.repository.TeacherRepository;
import com.school.management.repository.UserRepository;
import com.school.management.security.UserPrincipal;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * Phase 4 Teacher Management. Reuses existing Teacher/TeacherRepository,
 * User/Role, BCrypt, JWT and exception handling. Admin-only writes are
 * enforced at controller; ownership for teacher self-read here.
 */
@Service
public class TeacherService {

    public static final String TEACHER_ROLE = "TEACHER";
    public static final String ADMIN_ROLE = "ADMIN";

    private final TeacherRepository teacherRepository;
    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final SectionRepository sectionRepository;
    private final SubjectRepository subjectRepository;
    private final PasswordEncoder passwordEncoder;

    public TeacherService(TeacherRepository teacherRepository,
                          UserRepository userRepository,
                          RoleRepository roleRepository,
                          SectionRepository sectionRepository,
                          SubjectRepository subjectRepository,
                          PasswordEncoder passwordEncoder) {
        this.teacherRepository = teacherRepository;
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.sectionRepository = sectionRepository;
        this.subjectRepository = subjectRepository;
        this.passwordEncoder = passwordEncoder;
    }

    // ---------- CRUD ----------

    @Transactional(readOnly = true)
    public List<TeacherResponse> findAll(Boolean active) {
        List<Teacher> teachers = teacherRepository.findAllByOrderByIdAsc();
        return teachers.stream()
                .filter(t -> active == null || active.equals(t.getActive()))
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public TeacherResponse findById(Long id, UserPrincipal caller) {
        Teacher teacher = findEntity(id);
        assertCanRead(teacher, caller);
        return toResponse(teacher);
    }

    /** Current teacher's own profile. */
    @Transactional(readOnly = true)
    public TeacherResponse findOwnProfile(UserPrincipal caller) {
        Teacher teacher = findByUserId(caller.getId());
        return toResponse(teacher);
    }

    @Transactional
    public TeacherResponse create(TeacherRequest request) {
        String employeeId = request.employeeId().trim();
        String email = normalizeOptional(request.email());

        if (teacherRepository.existsByEmployeeId(employeeId)) {
            throw new DuplicateResourceException("Teacher with employee id '" + employeeId + "' already exists");
        }
        if (email != null && teacherRepository.existsByEmail(email)) {
            throw new DuplicateResourceException("Teacher with email '" + email + "' already exists");
        }

        Teacher teacher = new Teacher();
        teacher.setEmployeeId(employeeId);
        teacher.setFirstName(request.firstName().trim());
        teacher.setLastName(normalizeOptional(request.lastName()));
        teacher.setEmail(email);
        teacher.setPhone(normalizeOptional(request.phone()));
        teacher.setQualification(normalizeOptional(request.qualification()));
        teacher.setJoiningDate(request.joiningDate());
        teacher.setActive(Boolean.TRUE);

        // Step 5: link existing user OR admin-create a linked TEACHER login (BCrypt; never returned).
        teacher.setUser(resolveTeacherAccount(request, null, email));

        return toResponse(teacherRepository.save(teacher));
    }

    @Transactional
    public TeacherResponse update(Long id, TeacherRequest request) {
        Teacher existing = findEntity(id);
        String employeeId = request.employeeId().trim();
        String email = normalizeOptional(request.email());

        if (teacherRepository.existsByEmployeeIdAndIdNot(employeeId, id)) {
            throw new DuplicateResourceException("Teacher with employee id '" + employeeId + "' already exists");
        }
        if (email != null && teacherRepository.existsByEmailAndIdNot(email, id)) {
            throw new DuplicateResourceException("Teacher with email '" + email + "' already exists");
        }

        existing.setEmployeeId(employeeId);
        existing.setFirstName(request.firstName().trim());
        existing.setLastName(normalizeOptional(request.lastName()));
        existing.setEmail(email);
        existing.setPhone(normalizeOptional(request.phone()));
        existing.setQualification(normalizeOptional(request.qualification()));
        existing.setJoiningDate(request.joiningDate());

        // re-link/update account if provided
        User account = resolveTeacherAccount(request, existing.getId(), email);
        if (request.userId() != null || hasCreateLoginFields(request)) {
            existing.setUser(account);
        }

        return toResponse(teacherRepository.save(existing));
    }

    @Transactional
    public void delete(Long id) {
        Teacher teacher = findEntity(id);
        teacherRepository.delete(teacher); // @ManyToMany join rows removed; user/sections/subjects retained
    }

    // ---------- delete / deactivate ----------

    @Transactional
    public TeacherResponse deactivate(Long id) {
        Teacher teacher = findEntity(id);
        teacher.setActive(Boolean.FALSE);
        if (teacher.getUser() != null) {
            User user = teacher.getUser();
            user.setActive(Boolean.FALSE); // cannot log in while deactivated
            userRepository.save(user);
        }
        return toResponse(teacherRepository.save(teacher));
    }

    @Transactional
    public TeacherResponse activate(Long id) {
        Teacher teacher = findEntity(id);
        teacher.setActive(Boolean.TRUE);
        if (teacher.getUser() != null) {
            User user = teacher.getUser();
            user.setActive(Boolean.TRUE);
            userRepository.save(user);
        }
        return toResponse(teacherRepository.save(teacher));
    }

    // ---------- search ----------

    @Transactional(readOnly = true)
    public List<TeacherResponse> search(String name, String employeeId, String email,
                                        Boolean active, Long sectionId, Long subjectId) {
        return teacherRepository.search(name, employeeId, email, active, sectionId, subjectId)
                .stream().map(this::toResponse).toList();
    }

    // ---------- assignments (Step 3) ----------

    @Transactional(readOnly = true)
    public List<Long> assignedSectionIds(Long id) {
        return findEntity(id).getSections().stream().map(Section::getId).toList();
    }

    @Transactional(readOnly = true)
    public List<Long> assignedSubjectIds(Long id) {
        return findEntity(id).getSubjects().stream().map(Subject::getId).toList();
    }

    @Transactional(readOnly = true)
    public List<com.school.management.dto.SectionResponse> assignedSections(Long id) {
        return findEntity(id).getSections().stream().map(this::toSectionResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<com.school.management.dto.SubjectResponse> assignedSubjects(Long id) {
        return findEntity(id).getSubjects().stream().map(this::toSubjectResponse).toList();
    }

    @Transactional
    public TeacherResponse assignSections(Long id, AssignSectionsRequest request) {
        Teacher teacher = findEntity(id);
        Set<Section> sections = new HashSet<>();
        if (request != null && request.sectionIds() != null) {
            for (Long sectionId : request.sectionIds()) {
                sections.add(sectionRepository.findById(sectionId)
                        .orElseThrow(() -> new ResourceNotFoundException(
                                "Section with id " + sectionId + " was not found")));
            }
        }
        teacher.setSections(sections);
        return toResponse(teacherRepository.save(teacher));
    }

    @Transactional
    public TeacherResponse assignSubjects(Long id, AssignSubjectsRequest request) {
        Teacher teacher = findEntity(id);
        Set<Subject> subjects = new HashSet<>();
        if (request != null && request.subjectIds() != null) {
            for (Long subjectId : request.subjectIds()) {
                subjects.add(subjectRepository.findById(subjectId)
                        .orElseThrow(() -> new ResourceNotFoundException(
                                "Subject with id " + subjectId + " was not found")));
            }
        }
        teacher.setSubjects(subjects);
        return toResponse(teacherRepository.save(teacher));
    }

    // ---------- helpers ----------

    private Teacher findEntity(Long id) {
        return teacherRepository.findWithAssignmentsById(id)
                .orElseGet(() -> teacherRepository.findById(id)
                        .orElseThrow(() -> new ResourceNotFoundException("Teacher with id " + id + " was not found")));
    }

    private Teacher findByUserId(Long userId) {
        return teacherRepository.findByUser_Id(userId)
                .orElseThrow(() -> new ResourceNotFoundException("No teacher profile linked to current user"));
    }

    /** Admin can read any; teacher can read only their own profile. */
    private void assertCanRead(Teacher teacher, UserPrincipal caller) {
        if (caller == null) {
            throw new AccessDeniedException("Access denied");
        }
        if (isAdmin(caller)) {
            return;
        }
        if (isTeacher(caller) && teacher.getUser() != null
                && Objects.equals(teacher.getUser().getId(), caller.getId())) {
            return; // own profile
        }
        throw new AccessDeniedException("Access denied: you may not access this teacher record");
    }

    private boolean isAdmin(UserPrincipal p) {
        return p != null && ADMIN_ROLE.equals(p.getRoleName());
    }

    /** Used by @PreAuthorize SpEL: teacher has this section assigned (or admin). */
    public boolean isAssignedSection(UserPrincipal caller, Long sectionId) {
        if (caller == null || sectionId == null) {
            return false;
        }
        if (isAdmin(caller)) {
            return true;
        }
        return teacherRepository.findByUser_Id(caller.getId())
                .map(t -> Boolean.TRUE.equals(t.getActive())
                        && t.getSections().stream().anyMatch(s -> s.getId().equals(sectionId)))
                .orElse(false);
    }

    /** Used by @PreAuthorize SpEL: teacher has this subject assigned (or admin). */
    public boolean isAssignedSubject(UserPrincipal caller, Long subjectId) {
        if (caller == null || subjectId == null) {
            return false;
        }
        if (isAdmin(caller)) {
            return true;
        }
        return teacherRepository.findByUser_Id(caller.getId())
                .map(t -> Boolean.TRUE.equals(t.getActive())
                        && t.getSubjects().stream().anyMatch(s -> s.getId().equals(subjectId)))
                .orElse(false);
    }

    /** Used by @PreAuthorize SpEL: admin OR this teacher's own record (IDOR guard). */
    public boolean isTeacherSelfOrAdmin(UserPrincipal caller, Long teacherId) {
        if (caller == null) {
            return false;
        }
        if (isAdmin(caller)) {
            return true;
        }
        return teacherRepository.findById(teacherId)
                .map(t -> t.getUser() != null && Objects.equals(t.getUser().getId(), caller.getId()))
                .orElse(false);
    }

    private boolean isTeacher(UserPrincipal p) {
        return p != null && TEACHER_ROLE.equals(p.getRoleName());
    }

    private boolean hasCreateLoginFields(TeacherRequest request) {
        return request.username() != null && request.password() != null;
    }

    /** Link existing user OR admin-create a linked TEACHER user (BCrypt). */
    private User resolveTeacherAccount(TeacherRequest request, Long selfTeacherId, String teacherEmail) {
        // 1) link existing user
        if (request.userId() != null) {
            User user = userRepository.findById(request.userId())
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "User with id " + request.userId() + " was not found"));
            teacherRepository.findByUser_Id(user.getId())
                    .filter(t -> selfTeacherId == null || !t.getId().equals(selfTeacherId))
                    .ifPresent(t -> { throw new DuplicateResourceException(
                            "User with id " + user.getId() + " is already linked to another teacher"); });
            return user; // do not modify its password; never expose passwordHash
        }
        // 2) admin-create linked TEACHER account
        if (hasCreateLoginFields(request)) {
            String username = request.username().trim();
            if (userRepository.existsByUsername(username)) {
                throw new DuplicateResourceException("Username '" + username + "' already exists");
            }
            String userEmail = request.userEmail() != null ? request.userEmail().trim() : teacherEmail;
            if (userEmail == null || userEmail.isBlank()) {
                throw new IllegalArgumentException("A user email is required to create a teacher login account");
            }
            if (userRepository.existsByEmail(userEmail)) {
                throw new DuplicateResourceException("Email '" + userEmail + "' already exists");
            }
            var teacherRole = roleRepository.findByRoleName(TEACHER_ROLE)
                    .orElseThrow(() -> new IllegalStateException("Seeded role 'TEACHER' is missing"));
            User user = new User();
            user.setUsername(username);
            user.setEmail(userEmail);
            user.setPasswordHash(passwordEncoder.encode(request.password())); // BCrypt; raw discarded
            user.setRole(teacherRole);                                        // TEACHER; not from public reg
            user.setActive(Boolean.TRUE);
            return userRepository.save(user);
        }
        return null; // no login account
    }

    private String normalizeOptional(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }

    private com.school.management.dto.SectionResponse toSectionResponse(Section s) {
        return new com.school.management.dto.SectionResponse(
                s.getId(), s.getSectionName(),
                s.getSchoolClass() != null ? s.getSchoolClass().getId() : null,
                s.getSchoolClass() != null ? s.getSchoolClass().getClassName() : null);
    }

    private com.school.management.dto.SubjectResponse toSubjectResponse(Subject s) {
        return new com.school.management.dto.SubjectResponse(s.getId(), s.getSubjectName(), s.getSubjectCode());
    }

    private TeacherResponse toResponse(Teacher t) {
        Long userId = t.getUser() != null ? t.getUser().getId() : null;
        List<Long> sectionIds = t.getSections().stream().map(Section::getId).toList();
        List<Long> subjectIds = t.getSubjects().stream().map(Subject::getId).toList();
        return new TeacherResponse(
                t.getId(),
                t.getEmployeeId(),
                t.getFirstName(),
                t.getLastName(),
                t.getEmail(),
                t.getPhone(),
                t.getQualification(),
                t.getJoiningDate(),
                Boolean.TRUE.equals(t.getActive()),
                userId,
                sectionIds,
                subjectIds,
                t.getCreatedAt()
        );
    }
}
