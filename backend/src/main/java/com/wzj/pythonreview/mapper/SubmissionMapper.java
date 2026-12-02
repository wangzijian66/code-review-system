package com.wzj.pythonreview.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.wzj.pythonreview.entity.Submission;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface SubmissionMapper extends BaseMapper<Submission> {
}
