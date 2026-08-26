package br.com.tabelaprecos.api.importacao;

import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/admin/importacoes")
public class ImportacaoController {

    private final ImportacaoService importacoes;

    public ImportacaoController(ImportacaoService importacoes) {
        this.importacoes = importacoes;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ResumoDaImportacao registrar(@RequestBody @Valid NovaImportacao nova) {
        return importacoes.registrar(nova);
    }

    @GetMapping
    public List<Importacao> listar() {
        return importacoes.historico();
    }
}
