package com.wzj.pythonreview.support;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.wzj.pythonreview.entity.Assignment;
import com.wzj.pythonreview.entity.Course;
import com.wzj.pythonreview.entity.Grade;
import com.wzj.pythonreview.entity.RubricItem;
import com.wzj.pythonreview.entity.RunResult;
import com.wzj.pythonreview.entity.Submission;
import com.wzj.pythonreview.entity.SysUser;
import com.wzj.pythonreview.entity.TestCase;
import org.apache.ibatis.builder.MapperBuilderAssistant;

/**
 * 初始化 MyBatis-Plus 的 lambda 缓存，供纯 Mockito 单元测试使用。
 *
 * <p>MyBatis-Plus 的 {@code LambdaQueryWrapper} / {@code LambdaUpdateWrapper} 解析字段时
 * 依赖 {@link TableInfoHelper} 中已缓存的实体元数据。正常的 Spring 应用会在 Mapper 扫描时
 * 自动完成初始化，但纯 Mockito 测试没有启动容器，因此需要在这里显式初始化。</p>
 */
public final class MybatisTestSupport {

    private static final MybatisConfiguration CONFIGURATION = new MybatisConfiguration();

    private static boolean initialized;

    private MybatisTestSupport() {
    }

    public static synchronized void initEntityMetadata() {
        if (initialized) {
            return;
        }
        init(Submission.class);
        init(Assignment.class);
        init(Course.class);
        init(SysUser.class);
        init(TestCase.class);
        init(RubricItem.class);
        init(RunResult.class);
        init(Grade.class);
        initialized = true;
    }

    private static void init(Class<?> entityClass) {
        if (TableInfoHelper.getTableInfo(entityClass) != null) {
            return;
        }
        MapperBuilderAssistant assistant = new MapperBuilderAssistant(CONFIGURATION, entityClass.getName());
        assistant.setCurrentNamespace(entityClass.getName());
        TableInfoHelper.initTableInfo(assistant, entityClass);
    }
}
