package com.eventif.controller;

import com.eventif.dto.CategoriaDto;
import com.eventif.exception.RegraDeNegocioException;
import com.eventif.service.CategoriaService;
import jakarta.persistence.EntityNotFoundException;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/admin/categorias")
public class CategoriaAdminController {

    private final CategoriaService categoriaService;

    public CategoriaAdminController(CategoriaService categoriaService) {
        this.categoriaService = categoriaService;
    }

    @GetMapping
    public String listar(Model model) {
        model.addAttribute("categorias", categoriaService.listar());
        return "admin/categorias";
    }

    @GetMapping("/nova")
    public String nova(Model model) {
        model.addAttribute("form", new CategoriaDto(null, ""));
        return "admin/categoria-form";
    }

    @GetMapping("/{id}/editar")
    public String editar(@PathVariable Long id, Model model, RedirectAttributes mensagens) {
        try {
            model.addAttribute("form", categoriaService.buscar(id));
            return "admin/categoria-form";
        } catch (EntityNotFoundException ex) {
            mensagens.addFlashAttribute("mensagemErro", ex.getMessage());
            return "redirect:/admin/categorias";
        }
    }

    @PostMapping("/salvar")
    public String salvar(@Valid @ModelAttribute("form") CategoriaDto formulario,
                         BindingResult resultado, RedirectAttributes mensagens) {
        if (resultado.hasErrors()) {
            return "admin/categoria-form";
        }
        try {
            boolean nova = formulario.id() == null;
            categoriaService.salvar(formulario);
            mensagens.addFlashAttribute("mensagemSucesso", nova ? "Categoria criada." : "Categoria atualizada.");
            return "redirect:/admin/categorias";
        } catch (EntityNotFoundException ex) {
            resultado.reject("categoria.nao.encontrada", ex.getMessage());
            return "admin/categoria-form";
        }
    }

    @PostMapping("/{id}/excluir")
    public String excluir(@PathVariable Long id, RedirectAttributes mensagens) {
        try {
            categoriaService.excluir(id);
            mensagens.addFlashAttribute("mensagemSucesso", "Categoria removida.");
        } catch (EntityNotFoundException | RegraDeNegocioException ex) {
            mensagens.addFlashAttribute("mensagemErro", ex.getMessage());
        } catch (DataIntegrityViolationException ex) {
            mensagens.addFlashAttribute("mensagemErro", "Categoria vinculada a eventos não pode ser removida.");
        }
        return "redirect:/admin/categorias";
    }
}
