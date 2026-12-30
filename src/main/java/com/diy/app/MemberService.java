package com.diy.app;

import com.diy.framework.context.annotation.Component;
import com.diy.framework.transaction.annotation.Transactional;

@Component
public class MemberService {
    private final MemberRepository memberRepository;
    private final PointService pointService;

    public MemberService(MemberRepository memberRepository, PointService pointService) {
        this.memberRepository = memberRepository;
        this.pointService = pointService;
    }

    @Transactional
    public void transfer(String fromId, String toId, int amount) {
        Member from = memberRepository.findById(fromId).orElseThrow();
        Member to = memberRepository.findById(toId).orElseThrow();
        memberRepository.update(new Member(fromId, from.getMoney() - amount));
        memberRepository.update(new Member(toId, to.getMoney() + amount));
    }

    @Transactional
    public void join(String memberId) {
        memberRepository.save(new Member(memberId, 0));
        pointService.grant(memberId, 100);
    }
}
