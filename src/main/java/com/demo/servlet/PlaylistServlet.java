package com.demo.servlet;

import com.demo.dao.CollectDao;
import com.demo.dao.PlaylistDao;
import com.demo.dao.PlaylistTagDao;
import com.demo.dao.TagDao;
import com.demo.entity.Playlist;
import com.demo.entity.Tag;
import com.demo.entity.User;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * 歌单 Servlet，用 action 参数区分业务：
 *   GET  /playlist?action=list            全部歌单（支持 keyword 搜索）
 *   GET  /playlist?action=detail&id=      歌单详情
 *   GET  /playlist?action=add             新增歌单表单
 *   POST /playlist?action=add             提交新增（含主标签 + 附加标签多标签）
 *   GET  /playlist?action=edit&id=        编辑歌单表单（仅创建者）
 *   POST /playlist?action=edit&id=        提交编辑（含多标签，仅创建者）
 *   POST /playlist?action=delete&id=      删除歌单（仅创建者）
 *   GET  /playlist?action=my              我的歌单（仅登录用户）
 *
 * 所有写操作（POST）统一由 CsrfFilter 校验 csrfToken；
 * 编辑/删除额外校验「登录用户昵称 == 歌单创建者」。
 */
@WebServlet("/playlist")
public class PlaylistServlet extends HttpServlet {

    private static final Set<String> ALLOWED_COVERS =
            Set.of("forest", "rain", "ocean", "field", "stream", "wind", "fire", "night");
    private static final int TITLE_MAX = 100;
    private static final int DESCRIPTION_MAX = 500;
    private static final int MAX_TAGS = 8;

    private final PlaylistDao playlistDao = new PlaylistDao();
    private final PlaylistTagDao playlistTagDao = new PlaylistTagDao();
    private final TagDao tagDao = new TagDao();
    private final CollectDao collectDao = new CollectDao();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        String action = req.getParameter("action");
        if (action == null) {
            action = "list";
        }
        switch (action) {
            case "detail" -> detail(req, resp);
            case "add" -> showForm(req, resp, false);
            case "edit" -> showForm(req, resp, true);
            case "my" -> my(req, resp);
            default -> list(req, resp);
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        req.setCharacterEncoding("UTF-8");
        String action = req.getParameter("action");
        if ("add".equals(action)) {
            add(req, resp);
        } else if ("edit".equals(action)) {
            edit(req, resp);
        } else if ("delete".equals(action)) {
            delete(req, resp);
        } else {
            resp.sendRedirect(req.getContextPath() + "/playlist?action=list");
        }
    }

    /** 全部歌单，支持关键词搜索 */
    private void list(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        String keyword = req.getParameter("keyword");
        List<Playlist> list;
        if (keyword != null && !keyword.trim().isEmpty()) {
            String safeKeyword = keyword.trim();
            if (safeKeyword.length() > 100) {
                safeKeyword = safeKeyword.substring(0, 100);
            }
            list = playlistDao.search(safeKeyword);
            req.setAttribute("keyword", safeKeyword);
        } else {
            list = playlistDao.findAll();
        }
        req.setAttribute("playlistList", list);
        req.getRequestDispatcher("/playlist/list.jsp").forward(req, resp);
    }

    /** 我的歌单：按当前登录用户昵称匹配创建者 */
    private void my(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        User user = currentUser(req);
        if (user == null) {
            req.getSession().setAttribute("flash", "请先登录后再查看我的歌单");
            resp.sendRedirect(req.getContextPath() + "/login.jsp");
            return;
        }
        List<Playlist> list = playlistDao.findByCreator(user.getNickname());
        req.setAttribute("myList", list);
        req.getRequestDispatcher("/playlist/my.jsp").forward(req, resp);
    }

    /** 歌单详情，同时告诉页面当前用户是否已收藏、是否可编辑 */
    private void detail(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        int id = parseInt(req.getParameter("id"), 0);
        Playlist playlist = playlistDao.findById(id);
        if (playlist == null) {
            req.setAttribute("error", "歌单不存在或已被删除");
            list(req, resp);
            return;
        }

        User user = currentUser(req);
        if (user != null) {
            playlist.setCollected(collectDao.exists(user.getId(), id));
        }
        req.setAttribute("playlist", playlist);
        req.setAttribute("canManage", canManage(playlist, user));
        req.getRequestDispatcher("/playlist/detail.jsp").forward(req, resp);
    }

    /** 显示新增 / 编辑表单 */
    private void showForm(HttpServletRequest req, HttpServletResponse resp, boolean isEdit)
            throws ServletException, IOException {
        List<Tag> allTags = tagDao.findAll();
        req.setAttribute("tagList", allTags);
        if (isEdit) {
            int id = parseInt(req.getParameter("id"), 0);
            Playlist playlist = playlistDao.findById(id);
            User user = currentUser(req);
            if (playlist == null) {
                req.getSession().setAttribute("flashError", "歌单不存在或已被删除");
                resp.sendRedirect(req.getContextPath() + "/playlist?action=list");
                return;
            }
            if (!canManage(playlist, user)) {
                req.getSession().setAttribute("flashError", "只有歌单创建者可以编辑该歌单");
                resp.sendRedirect(req.getContextPath() + "/playlist?action=detail&id=" + id);
                return;
            }
            // 附加标签 id 集合（不含主标签），用于表单复选框回显
            Set<Integer> extraTagIds = new LinkedHashSet<>();
            for (Tag t : playlist.getTags()) {
                if (t.getId() != playlist.getTagId()) {
                    extraTagIds.add(t.getId());
                }
            }
            req.setAttribute("playlist", playlist);
            req.setAttribute("extraTagIds", extraTagIds);
            req.getRequestDispatcher("/playlist/edit.jsp").forward(req, resp);
        } else {
            req.getRequestDispatcher("/playlist/add.jsp").forward(req, resp);
        }
    }

    /** 提交新增歌单：服务端校验 + 白名单约束 + 多标签 */
    private void add(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        Form form = readForm(req);
        if (form.error != null) {
            forwardFormError(req, resp, form, false, 0);
            return;
        }

        User user = currentUser(req);
        String creator = user == null ? "游客" : user.getNickname();

        Playlist p = new Playlist();
        p.setTitle(form.title);
        p.setDescription(form.description);
        p.setCreator(creator);
        p.setTagId(form.tagId);
        p.setCover(form.cover);

        int newId = playlistDao.insert(p);
        if (newId <= 0) {
            forwardFormError(req, resp, form.withError("保存失败，请稍后再试"), false, 0);
            return;
        }
        // 写入附加标签（去掉主标签，避免重复）
        List<Integer> extras = new ArrayList<>(form.tagIds);
        extras.remove(Integer.valueOf(form.tagId));
        playlistTagDao.replaceTags(newId, extras);

        req.getSession().setAttribute("flash", "歌单创建成功");
        resp.sendRedirect(req.getContextPath() + "/playlist?action=detail&id=" + newId);
    }

    /** 提交编辑歌单：权限校验 + 服务端校验 + 更新基本信息与多标签 */
    private void edit(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        int id = parseInt(req.getParameter("id"), 0);
        Playlist existing = playlistDao.findById(id);
        User user = currentUser(req);
        if (existing == null) {
            req.getSession().setAttribute("flashError", "歌单不存在或已被删除");
            resp.sendRedirect(req.getContextPath() + "/playlist?action=list");
            return;
        }
        if (!canManage(existing, user)) {
            req.getSession().setAttribute("flashError", "只有歌单创建者可以编辑该歌单");
            resp.sendRedirect(req.getContextPath() + "/playlist?action=detail&id=" + id);
            return;
        }

        Form form = readForm(req);
        if (form.error != null) {
            forwardFormError(req, resp, form, true, id);
            return;
        }

        existing.setTitle(form.title);
        existing.setDescription(form.description);
        existing.setTagId(form.tagId);
        existing.setCover(form.cover);
        if (!playlistDao.update(existing)) {
            forwardFormError(req, resp, form.withError("保存失败，请稍后再试"), true, id);
            return;
        }
        List<Integer> extras = new ArrayList<>(form.tagIds);
        extras.remove(Integer.valueOf(form.tagId));
        playlistTagDao.replaceTags(id, extras);

        req.getSession().setAttribute("flash", "歌单已更新");
        resp.sendRedirect(req.getContextPath() + "/playlist?action=detail&id=" + id);
    }

    /** 删除歌单：权限校验 + 级联删除收藏与标签关联 */
    private void delete(HttpServletRequest req, HttpServletResponse resp)
            throws IOException {
        int id = parseInt(req.getParameter("id"), 0);
        Playlist existing = playlistDao.findById(id);
        User user = currentUser(req);
        if (existing == null) {
            req.getSession().setAttribute("flashError", "歌单不存在或已被删除");
            resp.sendRedirect(req.getContextPath() + "/playlist?action=list");
            return;
        }
        if (!canManage(existing, user)) {
            req.getSession().setAttribute("flashError", "只有歌单创建者可以删除该歌单");
            resp.sendRedirect(req.getContextPath() + "/playlist?action=detail&id=" + id);
            return;
        }

        playlistTagDao.deleteByPlaylist(id);
        boolean ok = playlistDao.delete(id);
        req.getSession().setAttribute(ok ? "flash" : "flashError",
                ok ? "歌单已删除" : "删除失败，请重试");
        resp.sendRedirect(req.getContextPath() + "/playlist?action=my");
    }

    // ---------------- 表单解析与校验 ----------------

    /** 读取并校验新增/编辑表单（主标签 tagId + 附加标签 tagIds[]） */
    private Form readForm(HttpServletRequest req) {
        Form f = new Form();
        f.title = trim(req.getParameter("title"));
        f.description = trim(req.getParameter("description"));
        f.cover = trim(req.getParameter("cover"));
        f.tagId = parseInt(req.getParameter("tagId"), 0);

        String[] rawTagIds = req.getParameterValues("tagIds");
        if (rawTagIds != null) {
            Set<Integer> valid = new LinkedHashSet<>();
            for (String raw : rawTagIds) {
                int tid = parseInt(raw, 0);
                if (tid > 0 && tagDao.findById(tid) != null) {
                    valid.add(tid);
                }
            }
            // 限制标签数量（含主标签），防止一次挂过多标签
            if (valid.size() > MAX_TAGS) {
                f.error = "标签数量不能超过 " + MAX_TAGS + " 个";
                return f;
            }
            f.tagIds = valid;
        }

        if (f.title.isEmpty()) {
            f.error = "歌单标题不能为空";
        } else if (f.title.length() > TITLE_MAX) {
            f.error = "歌单标题不能超过 100 个字符";
        } else if (f.description.length() > DESCRIPTION_MAX) {
            f.error = "歌单简介不能超过 500 个字符";
        } else if (f.tagId < 0 || (f.tagId > 0 && tagDao.findById(f.tagId) == null)) {
            f.error = "请选择有效的主标签";
        } else {
            if (f.cover.isEmpty()) {
                f.cover = "forest";
            }
            if (!ALLOWED_COVERS.contains(f.cover)) {
                f.error = "封面风格不合法";
            }
        }
        return f;
    }

    private void forwardFormError(HttpServletRequest req, HttpServletResponse resp, Form form,
                                  boolean isEdit, int id)
            throws ServletException, IOException {
        req.setAttribute("error", form.error);
        req.setAttribute("formTitle", form.title);
        req.setAttribute("formDescription", form.description);
        req.setAttribute("formTagId", form.tagId);
        req.setAttribute("formCover", form.cover);
        req.setAttribute("formTagIds", form.tagIds);
        req.setAttribute("tagList", tagDao.findAll());
        if (isEdit) {
            Playlist p = playlistDao.findById(id);
            req.setAttribute("playlist", p);
            Set<Integer> extra = new LinkedHashSet<>(form.tagIds);
            extra.remove(Integer.valueOf(form.tagId));
            req.setAttribute("extraTagIds", extra);
            req.getRequestDispatcher("/playlist/edit.jsp").forward(req, resp);
        } else {
            req.getRequestDispatcher("/playlist/add.jsp").forward(req, resp);
        }
    }

    /** 权限判断：登录用户昵称与创建者一致才可管理（游客创建的歌单不可改删） */
    private boolean canManage(Playlist p, User user) {
        return user != null && p != null && user.getNickname() != null
                && user.getNickname().equals(p.getCreator());
    }

    private User currentUser(HttpServletRequest req) {
        HttpSession session = req.getSession(false);
        return session == null ? null : (User) session.getAttribute("loginUser");
    }

    private int parseInt(String s, int def) {
        try {
            return Integer.parseInt(s);
        } catch (NumberFormatException e) {
            return def;
        }
    }

    private String trim(String s) {
        return s == null ? "" : s.trim();
    }

    /** 表单数据载体 */
    private static class Form {
        String title;
        String description;
        String cover;
        int tagId;
        Set<Integer> tagIds = new LinkedHashSet<>();
        String error;

        Form withError(String msg) {
            this.error = msg;
            return this;
        }
    }
}
