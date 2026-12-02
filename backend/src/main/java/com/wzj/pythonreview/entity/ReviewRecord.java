package com.wzj.pythonreview.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("review_record")
public class ReviewRecord {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long submissionId;

    private Long teacherId;

    private BigDecimal aiScoreSnapshot;

    private String scoreDetailJson;

    private BigDecimal finalScore;

    private String comment;

    private String decision;

    private LocalDateTime createdAt;
}
