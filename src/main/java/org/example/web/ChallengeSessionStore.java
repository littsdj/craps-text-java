package org.example.web;

import org.example.engine.ChallengeSession;
import org.springframework.stereotype.Component;

/**
 * Store for 20-Roll Challenge runs. Separate from {@link GameSessionStore} so the two modes
 * can't collide on ids, but bounded identically by {@link SessionStore}.
 *
 * <p>Note that a finished run stays here until it idles out, which is what lets the player
 * submit their score afterwards — the score is read off the stored session rather than being
 * trusted from the client.
 */
@Component
public class ChallengeSessionStore extends SessionStore<ChallengeSession> {

    public ChallengeSession create() {
        // No parameters: the challenge's starting bankroll is fixed so scores stay comparable.
        return add(new ChallengeSession());
    }

    @Override
    protected String idOf(ChallengeSession session) {
        return session.getId();
    }

    @Override
    protected String describe() {
        return "challenge run";
    }
}
