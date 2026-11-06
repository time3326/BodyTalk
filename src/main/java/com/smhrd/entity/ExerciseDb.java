package com.smhrd.entity;

import java.math.BigDecimal;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Getter
@Setter
@NoArgsConstructor
@Table(name = "exercise_db")
public class ExerciseDb {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "exercise_id")
    private Integer exerciseId;                  // 운동 번호

    @Column(name = "exercise_name", nullable = false, length = 100)
    private String exerciseName;                 // 운동 이름

    @Column(nullable = false, length = 20)
    private String category;                     // 운동 분류

    @Column(nullable = false, precision = 4, scale = 1)
    private BigDecimal met;                      // MET

    @Column(name = "default_sets")
    private Byte defaultSets;                    // 기본 세트

    @Column(name = "default_reps")
    private Short defaultReps;                   // 기본 횟수

    @Column(name = "default_minutes")
    private Short defaultMinutes;                // 기본 시간

    @Column(nullable = false, length = 20)
    private String place;                        // 운동 장소

    @Column(name = "body_part", length = 20)
    private String bodyPart;                     // 운동 부위

    @Column(name = "video_url", length = 300)
    private String videoUrl;                     // 운동 방법 영상 URL

    @Column(length = 200)
    private String source;                       // 자료 출처
}