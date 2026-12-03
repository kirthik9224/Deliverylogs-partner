package com.deliverylog.entity;

import com.deliverylog.entity.enums.SalaryImpactType;
import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(name = "problem_catalog")
public class ProblemCatalog extends BaseAuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "problem_number", nullable = false, unique = true)
    private Integer problemNumber;

    @Column(nullable = false, unique = true, length = 60)
    private String code;

    @Column(nullable = false, length = 120)
    private String name;

    @Column(nullable = false, length = 40)
    private String category;

    @Column(name = "source_group", nullable = false, length = 40)
    private String sourceGroup;

    @Enumerated(EnumType.STRING)
    @Column(name = "salary_impact_type", nullable = false, length = 30)
    private SalaryImpactType salaryImpactType = SalaryImpactType.NONE;

    @Column(name = "default_impact_amount", nullable = false, precision = 10, scale = 2)
    private BigDecimal defaultImpactAmount = BigDecimal.ZERO;

    @Column(nullable = false)
    private Boolean active = true;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Integer getProblemNumber() { return problemNumber; }
    public void setProblemNumber(Integer problemNumber) { this.problemNumber = problemNumber; }

    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }

    public String getSourceGroup() { return sourceGroup; }
    public void setSourceGroup(String sourceGroup) { this.sourceGroup = sourceGroup; }

    public SalaryImpactType getSalaryImpactType() { return salaryImpactType; }
    public void setSalaryImpactType(SalaryImpactType salaryImpactType) { this.salaryImpactType = salaryImpactType; }

    public BigDecimal getDefaultImpactAmount() { return defaultImpactAmount; }
    public void setDefaultImpactAmount(BigDecimal defaultImpactAmount) { this.defaultImpactAmount = defaultImpactAmount; }

    public Boolean getActive() { return active; }
    public void setActive(Boolean active) { this.active = active; }
}
