package com.wzj.pythonreview.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("course_class")
public class CourseClass {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long courseId;

    private Long clazzId;

    private LocalDateTime createdAt;
}
