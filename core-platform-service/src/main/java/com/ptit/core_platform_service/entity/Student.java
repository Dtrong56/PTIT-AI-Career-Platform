package com.ptit.core_platform_service.entity;

import jakarta.persistence.*;
import lombok.*;

import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "students")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Student {

    @Id
    @Column(name = "student_id", nullable = false, updatable = false)
    private String studentId;

    @OneToMany(mappedBy = "student")
    @Builder.Default
    private List<CV> cvs = new ArrayList<>();

    @OneToMany(mappedBy = "student")
    @Builder.Default
    private List<JD> jds = new ArrayList<>();
}