package com.wzj.pythonreview.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("ai_review")
public class AiReview {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long submissionId;

    private String model;

    private Integer promptTokens;

    private Integer completionTokens;

    private BigDecimal cost;

    private String resultJson;

    private BigDecimal confidence;

    private BigDecimal riskScore;

    private String status;

    private String errorMessage;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
