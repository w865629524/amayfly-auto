package com.amayfly.blog.web;

import java.util.List;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@Controller
public class HomeController {

    @GetMapping("/")
    public String index(Model model) {
        model.addAttribute("posts", List.of(
                new DemoPost("welcome", "欢迎来到 Amayfly", "这是首版首页占位内容，后续迭代会接入真实博客列表。"),
                new DemoPost("iteration-1", "迭代 1 正在构建", "用户登录、资料管理和后台基础界面已进入实现。")
        ));
        model.addAttribute("tags", List.of("Engineering", "Life", "Notes"));
        return "index";
    }

    @GetMapping("/posts/{slug}")
    public String post(@PathVariable String slug, Model model) {
        model.addAttribute("slug", slug);
        model.addAttribute("title", "博客内容占位页");
        model.addAttribute("content", "博客正文渲染将在后续迭代接入 OSS Markdown 发布流程。");
        return "post-detail";
    }

    public record DemoPost(String slug, String title, String summary) {
    }
}
