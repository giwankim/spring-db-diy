package com.diy.app;

import com.diy.framework.context.annotation.Component;
import com.diy.framework.transaction.annotation.Transactional;

@Component
public class PointService {
    private final MemberRepository memberRepository;

    public PointService(MemberRepository memberRepository) {
        this.memberRepository = memberRepository;
    }

    @Transactional
    public void grant(String memberId, int point) {
        Member member = memberRepository.findById(memberId).orElseThrow();
        memberRepository.update(new Member(memberId, member.getMoney() + point));
    }
}
