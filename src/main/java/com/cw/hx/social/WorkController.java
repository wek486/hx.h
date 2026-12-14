package com.cw.hx.social;

import com.cw.hx.pojo.Resultful;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import java.util.List;

@RestController
@RequestMapping("/social")
public class WorkController {
    private final WorkService works;
    private final SocialService social;

    public WorkController(WorkService works, SocialService social) {
        this.works = works;
        this.social = social;
    }

    @PostMapping(value = "/works", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public Resultful publish(@RequestAttribute("userId") long userId, @RequestParam MultipartFile file,
                              @RequestParam String title, @RequestParam(defaultValue = "") String category) throws Exception {
        return Resultful.success(works.publish(userId, file, title, category));
    }

    @PostMapping(value = "/admin/works/batch", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public Resultful batch(@RequestAttribute("userId") long userId, @RequestParam("files") List<MultipartFile> files,
                            @RequestParam(defaultValue = "") String category) {
        social.requireAdmin(userId);
        return Resultful.success(works.batch(userId, files, category));
    }
}

