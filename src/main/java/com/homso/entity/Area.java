
package com.homso.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "areas")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Area {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long areaId;

    @Column(nullable = false, length = 100)
    private String areaName;

    @Column(nullable = false, length = 100)
    private String city;

    @Column(nullable = false)
    private Boolean active = true;
}
