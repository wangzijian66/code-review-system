package com.wzj.pythonreview.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("run_result")
public class RunResult {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long submissionId;

    private Long testCaseId;

    private String status;

    private String actualOutput;

    private String errorMessage;

    private Integer timeMs;

    private Integer memoryKb;

    private LocalDateTime createdAt;
}
