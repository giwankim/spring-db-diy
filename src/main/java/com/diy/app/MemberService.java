package com.diy.app;

import com.diy.framework.context.annotation.Component;
import com.diy.framework.transaction.annotation.Transactional;

@Component
public class MemberService {
    private final MemberRepository memberRepository;

    public MemberService(MemberRepository memberRepository) {
        this.memberRepository = memberRepository;
    }

    @Transactional
    public void transfer(String fromId, String toId, int amount) {
        Member from = memberRepository.findById(fromId).orElseThrow();
        Member to = memberRepository.findById(toId).orElseThrow();
        memberRepository.update(new Member(fromId, from.getMoney() - amount));
        memberRepository.update(new Member(toId, to.getMoney() + amount));
    }
}
