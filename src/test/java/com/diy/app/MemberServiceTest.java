package com.diy.app;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

import com.diy.framework.context.ApplicationContext;
import com.diy.framework.dao.DataAccessException;
import com.diy.framework.jdbc.datasource.DataSource;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.sql.Statement;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class MemberServiceTest {
    MemberService memberService;
    MemberRepository memberRepository;
    DataSource dataSource;

    @BeforeEach
    void setUp() throws SQLException {
        ApplicationContext context = new ApplicationContext("com.diy.app");
        context.initialize();

        memberService = context.getBean(MemberService.class);
        memberRepository = context.getBean(MemberRepository.class);
        dataSource = context.getBean(DataSource.class);

        execute("runscript from 'classpath:/schema.sql'");
    }

    @Test
    void transfer() {
        memberRepository.save(new Member("memberA", 1000));
        memberRepository.save(new Member("memberB", 2000));

        memberService.transfer("memberA", "memberB", 500);

        assertThat(memberRepository.findById("memberA"))
                .hasValueSatisfying(m -> assertThat(m.getMoney()).isEqualTo(500));
        assertThat(memberRepository.findById("memberB"))
                .hasValueSatisfying(m -> assertThat(m.getMoney()).isEqualTo(2500));
    }

    @Test
    void transferRollsBack() throws SQLException {
        memberRepository.save(new Member("memberA", 1000));
        memberRepository.save(new Member("memberB", 2000));
        execute("alter table member add constraint money_limit check (money <= 2000)");

        // memberA -> 500 succeeds, then memberB -> 2500 violates the constraint
        assertThatExceptionOfType(DataAccessException.class)
                .isThrownBy(() -> memberService.transfer("memberA", "memberB", 500))
                .withCauseInstanceOf(SQLIntegrityConstraintViolationException.class);

        assertThat(memberRepository.findById("memberA"))
                .hasValueSatisfying(m -> assertThat(m.getMoney()).isEqualTo(1000));
        assertThat(memberRepository.findById("memberB"))
                .hasValueSatisfying(m -> assertThat(m.getMoney()).isEqualTo(2000));
    }

    @Test
    void join() {
        memberService.join("memberA");

        Optional<Member> found = memberRepository.findById("memberA");
        assertThat(found).hasValueSatisfying(m -> assertThat(m.getMoney()).isEqualTo(100));
    }

    @Test
    void joinRollsBackWhenPointGrantFails() throws SQLException {
        execute("alter table member add constraint money_limit check (money < 100)");

        assertThatExceptionOfType(DataAccessException.class)
                .isThrownBy(() -> memberService.join("memberA"))
                .withCauseInstanceOf(SQLIntegrityConstraintViolationException.class);

        assertThat(memberRepository.findById("memberA")).isEmpty();
    }

    private void execute(String sql) throws SQLException {
        try (Connection connection = dataSource.getConnection();
                Statement statement = connection.createStatement()) {
            statement.execute(sql);
        }
    }
}
