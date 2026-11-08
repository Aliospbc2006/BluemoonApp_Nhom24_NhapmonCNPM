package vn.bluemoon.service;

import java.util.Optional;

/**
 * [S1-T10] Giữ phiên đăng nhập hiện tại. Mọi service nghiệp vụ gọi {@link #require(Permission)} nên việc chặn truy cập
 * khi chưa đăng nhập (AC-US01-03) nằm ở tầng service, không chỉ ở việc ẩn menu.
 * [S1-T47] require(Permission) kiểm tra quyền theo vai trò.
 */
public final class SessionContext {

    // >>> [S1-T10] bắt đầu: giữ phiên hiện tại, start/end, requireLogin (chặn khi chưa đăng nhập)
    private volatile Session current;

    public Optional<Session> current() {
        return Optional.ofNullable(current);
    }

    void start(Session session) {
        this.current = session;
    }

    public void end() {
        this.current = null;
    }

    /** [S1-T10] Phải đã đăng nhập. */
    public Session requireLogin() {
        Session session = current;
        if (session == null) {
            throw new AuthenticationRequiredException();
        }
        return session;
    }
    // <<< [S1-T10] kết thúc

    // >>> [S1-T47] bắt đầu: require(Permission): kiểm tra quyền theo vai trò
    /** [S1-T47] Phải đã đăng nhập và vai trò có quyền này. */
    public Session require(Permission permission) {
        Session session = requireLogin();
        if (!session.can(permission)) {
            throw new AccessDeniedException();
        }
        return session;
    }
    // <<< [S1-T47] kết thúc
}
