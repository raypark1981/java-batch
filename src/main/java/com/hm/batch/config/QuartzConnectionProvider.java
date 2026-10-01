package com.hm.batch.config;

import org.quartz.utils.ConnectionProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.datasource.DataSourceUtils;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.SQLException;

/**
 * Quartz JDBC JobStore가 별도 커넥션풀을 새로 만들지 않고, Spring이 관리하는 DataSource를 그대로 쓰도록 연결하는 브릿지.
 *
 * application.yml의 아래 설정으로 Quartz가 이 클래스를 통해 커넥션을 얻는다.
 * <pre>
 * org.quartz.jobStore.dataSource: springDataSource
 * org.quartz.dataSource.springDataSource.connectionProvider.class: com.hm.batch.config.QuartzConnectionProvider
 * </pre>
 *
 * Quartz는 이 클래스를 스프링 빈이 아니라 리플렉션으로 직접 생성해서 쓰기 때문에,
 * DataSource 주입은 static 필드로 받아야 한다(스프링 컨텍스트 초기화 이후 Quartz가 뒤늦게 인스턴스화하므로).
 *
 * TODO 미확인: 실제 회사 소스의 구현 방식(정적 필드 주입 방식이 맞는지, 아니면 다른 방식인지) 확인 필요.
 *              여기선 이 패턴이 Spring+Quartz JDBCJobStore 연동의 정석 방식이라 이렇게 재현함.
 */
@Component
public class QuartzConnectionProvider implements ConnectionProvider {

    private static DataSource dataSource;

    @Autowired
    public void setDataSource(DataSource dataSource) {
        QuartzConnectionProvider.dataSource = dataSource;
    }

    @Override
    public Connection getConnection() throws SQLException {
        return DataSourceUtils.getConnection(dataSource);
    }

    @Override
    public void shutdown() {
        // 공용 DataSource를 쓰므로 여기서 별도로 닫지 않음 (Spring 컨테이너가 관리)
    }

    @Override
    public void initialize() {
        if (dataSource == null) {
            throw new IllegalStateException("DataSource가 아직 주입되지 않았습니다. 스프링 컨텍스트 초기화 순서를 확인하세요.");
        }
    }
}
