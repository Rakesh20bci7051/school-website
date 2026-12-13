package com.school.controller;

import com.school.model.Fee;
import com.school.repository.FeeRepository;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/admin/fees")
public class AdminFeeController {

    private final FeeRepository repo;

    public AdminFeeController(FeeRepository repo) {
        this.repo = repo;
    }

    @GetMapping
    public String list(@RequestParam(required = false) Long edit, Model m) {
        m.addAttribute("fees", repo.findByDeletedFalseOrderBySortOrderAscIdAsc());
        m.addAttribute("fee", edit == null ? new Fee() : repo.findById(edit).orElse(new Fee()));
        return "admin/fees";
    }

    @PostMapping("/save")
    public String save(@Valid @ModelAttribute("fee") Fee form, BindingResult br, Model m, RedirectAttributes ra) {
        if (br.hasErrors()) {
            m.addAttribute("fees", repo.findByDeletedFalseOrderBySortOrderAscIdAsc());
            return "admin/fees";
        }
        Fee f = form.getId() == null ? new Fee() : repo.findById(form.getId()).orElse(new Fee());
        f.setClassName(form.getClassName().trim());
        f.setAdmissionFee(form.getAdmissionFee());
        f.setTuitionFee(form.getTuitionFee());
        f.setOtherFee(form.getOtherFee());
        f.setSortOrder(form.getSortOrder());
        repo.save(f);
        ra.addFlashAttribute("success", "Fee saved.");
        return "redirect:/admin/fees";
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable Long id, RedirectAttributes ra) {
        repo.findById(id).ifPresent(f -> {
            f.archive();
            repo.save(f);
        });
        ra.addFlashAttribute("success", "Fee row archived. You can restore it from Archive.");
        return "redirect:/admin/fees";
    }
}
