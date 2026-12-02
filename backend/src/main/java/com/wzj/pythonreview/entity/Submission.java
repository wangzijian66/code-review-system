package com.wzj.pythonreview.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("submission")
public class Submission {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long assignmentId;

    private Long studentId;

    private String fileName;

    private String sourceCode;

    private Integer attemptNo;

    private String status;

    private BigDecimal functionalScore;

    private BigDecimal aiScore;

    private BigDecimal finalScore;

    private LocalDateTime submittedAt;

    private LocalDateTime judgedAt;

    @TableLogic
    private Integer deleted;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
