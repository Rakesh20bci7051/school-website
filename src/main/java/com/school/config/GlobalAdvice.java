package com.school.config;

import com.school.model.PageContent;
import com.school.repository.PageContentRepository;
import com.school.util.WebUtil;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.HashMap;
import java.util.Map;

@ControllerAdvice
public class GlobalAdvice {

    private final PageContentRepository contents;

    public GlobalAdvice(PageContentRepository contents) {
        this.contents = contents;
    }

    /** Editable site text (name, contact details ...) available in every template as ${site['KEY']}. */
    @ModelAttribute("site")
    public Map<String, String> site() {
        Map<String, String> m = new HashMap<>();
        for (PageContent c : contents.findAll()) {
            m.put(c.getContentKey(), c.getContentValue() == null ? "" : c.getContentValue());
        }
        return m;
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public String tooLarge(HttpServletRequest req, RedirectAttributes ra) {
        ra.addFlashAttribute("error", "Upload too large. Each file can be at most 5 MB.");
        return WebUtil.back(req, "/admin");
    }
}
