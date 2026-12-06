package org.bcc.bloom.service;

import org.bcc.bloom.dao.CompradorDAO;
import org.bcc.bloom.dao.CompradorDAOImpl;
import org.bcc.bloom.dao.VendedorDAO;
import org.bcc.bloom.dao.VendedorDAOImpl;
import org.bcc.bloom.exception.CampoObrigatorioException;
import org.bcc.bloom.exception.CnpjInvalidoException;
import org.bcc.bloom.exception.CpfInvalidoException;
import org.bcc.bloom.exception.CredenciaisInvalidasException;
import org.bcc.bloom.exception.EmailInvalidoException;
import org.bcc.bloom.exception.EmailJaCadastradoException;
import org.bcc.bloom.exception.RecursoNaoEncontradoException;
import org.bcc.bloom.exception.SenhaInvalidaException;
import org.bcc.bloom.exception.ValorInvalidoException;
import org.bcc.bloom.model.Comprador;
import org.bcc.bloom.model.Usuario;
import org.bcc.bloom.model.Vendedor;
import org.mindrot.jbcrypt.BCrypt;
import java.util.List;

public class UsuarioService {

    private static final long LIMITE_DEPOSITO_CENTAVOS = 10_000;

    private final VendedorDAO vendedorDAO = new VendedorDAOImpl();
    private final CompradorDAO compradorDAO = new CompradorDAOImpl();

    public List<Comprador> listarCompradores(int pagina, int tamanho) {
        if (pagina < 0 || tamanho <= 0) throw new ValorInvalidoException("Paginação inválida.");
        return compradorDAO.listarPaginado(pagina, tamanho);
    }

    public int contarCompradores() {
        return compradorDAO.contarTotal();
    }

    public Vendedor buscarVendedorPorLoja(long lojaId) {
        if (lojaId <= 0) throw new ValorInvalidoException("ID da loja inválido.");
        return vendedorDAO.buscarPorLojaId(lojaId);
    }

    public void sincronizarSaldoVendedor(Vendedor vendedor) {
        if (vendedor == null || vendedor.getId() == null || vendedor.getId() <= 0) {
            throw new ValorInvalidoException("Vendedor ou ID inválido.");
        }
        Vendedor vendedorAtual = vendedorDAO.buscarPorId(vendedor.getId());
        if (vendedorAtual == null) {
            throw new RecursoNaoEncontradoException("Vendedor não encontrado.");
        }
        vendedor.setSaldo(vendedorAtual.getSaldo());
    }

    public void atualizarPerfil(Usuario usuario) {
        if (usuario == null || usuario.getId() == null || usuario.getId() <= 0)
            throw new ValorInvalidoException("Usuário ou ID inválido.");
        if (usuario.getNome() == null || usuario.getNome().isBlank())
            throw new CampoObrigatorioException("O nome é obrigatório.");
        validarEmail(usuario.getEmail());
        Comprador compradorComEmail = compradorDAO.buscarPorEmail(usuario.getEmail());
        Vendedor vendedorComEmail = vendedorDAO.buscarPorEmail(usuario.getEmail());
        if (compradorComEmail != null && !(usuario instanceof Comprador
                && usuario.getId().equals(compradorComEmail.getId()))
                || vendedorComEmail != null && !(usuario instanceof Vendedor
                && usuario.getId().equals(vendedorComEmail.getId()))) {
            throw new EmailJaCadastradoException("Já existe uma conta cadastrada com esse e-mail.");
        }
        if (usuario instanceof Comprador comprador) {
            if (!cpfValido(comprador.getCpf())) throw new CpfInvalidoException("CPF inválido.");
            compradorDAO.atualizar(comprador);
        } else if (usuario instanceof Vendedor vendedor) {
            if (!cnpjValido(vendedor.getCnpj())) throw new CnpjInvalidoException("CNPJ inválido.");
            vendedorDAO.atualizar(vendedor);
        } else {
            throw new ValorInvalidoException("Tipo de usuário inválido.");
        }
    }

    public void alterarSenha(Usuario usuario, String senhaAtual, String senhaNova) {
        if (usuario == null || usuario.getId() == null || !senhaConfere(senhaAtual, usuario.getSenha()))
            throw new CredenciaisInvalidasException("A senha atual está incorreta.");
        validarSenha(senhaNova);
        String hash = BCrypt.hashpw(senhaNova, BCrypt.gensalt());
        if (usuario instanceof Comprador) compradorDAO.atualizarSenha(usuario.getId(), hash);
        else if (usuario instanceof Vendedor) vendedorDAO.atualizarSenha(usuario.getId(), hash);
        else throw new ValorInvalidoException("Tipo de usuário inválido.");
        usuario.setSenha(hash);
    }

    public Comprador cadastrarComprador(String nome, String email, String senha, String cpf) {
        String emailLimpo = email == null ? null : email.trim();
        String cpfLimpo = apenasDigitos(cpf);

        validarDados(nome, emailLimpo, cpfLimpo, senha);
        garantirEmailLivre(emailLimpo);

        String senhaCriptografada = BCrypt.hashpw(senha, BCrypt.gensalt());
        Comprador comprador = new Comprador(nome.trim(), emailLimpo, senhaCriptografada, cpfLimpo);
        compradorDAO.salvar(comprador);
        return comprador;
    }

    public Vendedor cadastrarVendedor(String nome, String email, String senha, String cnpj) {
        return cadastrarVendedor(nome, email, senha, cnpj, null);
    }

    public Vendedor cadastrarVendedor(String nome, String email, String senha, String cnpj, String celular) {
        String emailLimpo = email == null ? null : email.trim();
        String cnpjLimpo = apenasDigitos(cnpj);

        validarDadosVendedor(nome, emailLimpo, cnpjLimpo, senha);
        garantirEmailLivre(emailLimpo);

        String senhaCriptografada = BCrypt.hashpw(senha, BCrypt.gensalt());
        Vendedor vendedor = new Vendedor(nome.trim(), emailLimpo, senhaCriptografada, cnpjLimpo);
        vendedor.setCelular(apenasDigitos(celular));
        vendedorDAO.salvarVendedor(vendedor);
        return vendedor;
    }

    public Usuario buscarPorId(long id) {
        if (id <= 0) {
            throw new ValorInvalidoException("ID inválido.");
        }

        Comprador comprador = compradorDAO.buscarPorId(id);
        Vendedor vendedor = vendedorDAO.buscarPorId(id);

        if (comprador != null && vendedor != null) {
            throw new ValorInvalidoException(
                    "ID ambíguo: informe se deseja buscar um comprador ou vendedor."
            );
        }

        if (comprador != null) {
            return comprador;
        }

        if (vendedor != null) {
            return vendedor;
        }

        throw new RecursoNaoEncontradoException("Usuário não encontrado.");
    }

    public void atualizar(Usuario usuario) {
        if (usuario == null || usuario.getId() == null || usuario.getId() <= 0) {
            throw new ValorInvalidoException("Usuário ou ID inválido.");
        }

        if (usuario instanceof Comprador comprador) {
            compradorDAO.atualizar(comprador);
        } else if (usuario instanceof Vendedor vendedor) {
            vendedorDAO.atualizar(vendedor);
        } else {
            throw new ValorInvalidoException("Tipo de usuário inválido.");
        }
    }

    public void remover(long id) {
        if (id <= 0) {
            throw new ValorInvalidoException("ID inválido.");
        }

        Comprador comprador = compradorDAO.buscarPorId(id);
        Vendedor vendedor = vendedorDAO.buscarPorId(id);

        if (comprador != null && vendedor != null) {
            throw new ValorInvalidoException(
                    "ID ambíguo: informe se deseja remover um comprador ou vendedor."
            );
        }

        if (comprador != null) {
            compradorDAO.remover(id);
            return;
        }

        if (vendedor != null) {
            vendedorDAO.remover(id);
            return;
        }

        throw new RecursoNaoEncontradoException("Usuário não encontrado.");
    }

    public Vendedor cadastrar(String nome, String email, String senha, String cadastro, String tipo) {
        if ("Vendedor".equalsIgnoreCase(tipo)) {
            return cadastrarVendedor(nome, email, senha, cadastro);
        }
        if ("Comprador".equalsIgnoreCase(tipo)) {
            cadastrarComprador(nome, email, senha, cadastro);
            return null;
        }
        throw new ValorInvalidoException("Erro: Tipo de utilizador inválido: " + tipo);
    }

    public Usuario login(String email, String senha) {
        if (email == null || senha == null) {
            throw new CredenciaisInvalidasException(
                    "Credenciais inválidas! Verifique o e-mail e a senha."
            );
        }

        String emailLimpo = email.trim();

        Usuario usuario = compradorDAO.buscarPorEmail(emailLimpo);

        if (usuario == null) {
            usuario = vendedorDAO.buscarPorEmail(emailLimpo);
        }

        if (usuario == null || !senhaConfere(senha, usuario.getSenha())) {
            throw new CredenciaisInvalidasException(
                    "Credenciais inválidas! Verifique o e-mail e a senha."
            );
        }

        return usuario;
    }

    private boolean senhaConfere(String senha, String hash) {
        try {
            return BCrypt.checkpw(senha, hash);
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    public void depositar(Usuario usuario, Long valor) {
        if (usuario == null) {
            throw new RecursoNaoEncontradoException("Erro: Usuário não informado.");
        }

        if (valor == null || valor <= 0) {
            throw new ValorInvalidoException(
                    "Erro: O valor do depósito deve ser maior que zero."
            );
        }

        if (valor > LIMITE_DEPOSITO_CENTAVOS) {
            throw new ValorInvalidoException("Cada depósito pode ser de até R$ 100,00.");
        }

        long novoSaldo = Math.addExact(usuario.getSaldo(), valor);
        if (usuario.getId() != null) {
            if (usuario instanceof Comprador) {
                compradorDAO.adicionarSaldo(usuario.getId(), valor);
            } else if (usuario instanceof Vendedor) {
                vendedorDAO.adicionarSaldo(usuario.getId(), valor);
            } else {
                throw new ValorInvalidoException("Tipo de usuário inválido.");
            }
        } else {
            throw new ValorInvalidoException("O usuário precisa estar cadastrado para receber um depósito.");
        }

        usuario.setSaldo(novoSaldo);
    }

    public void validarDados(String nome, String email, String cpf, String senha) {
        exigirCampos(nome, email, cpf, senha, "CPF");
        validarEmail(email);

        if (!cpfValido(cpf)) {
            throw new CpfInvalidoException("Erro: CPF inválido.");
        }

        validarSenha(senha);
    }

    public void validarDadosVendedor(String nome, String email, String cnpj, String senha) {
        exigirCampos(nome, email, cnpj, senha, "CNPJ");
        validarEmail(email);

        String cnpjLimpo = apenasDigitos(cnpj);

        if (!cnpjValido(cnpjLimpo)) {
            throw new CnpjInvalidoException("Erro: CNPJ inválido.");
        }

        validarSenha(senha);
    }

    public boolean documentoCpfValido(String cpf) {
        return cpfValido(apenasDigitos(cpf));
    }

    public boolean documentoCnpjValido(String cnpj) {
        return cnpjValido(apenasDigitos(cnpj));
    }

    private void exigirCampos(String nome, String email, String documento, String senha, String rotuloDocumento) {
        if (nome == null || nome.isBlank()) {
            throw new CampoObrigatorioException("Erro: O nome é obrigatório.");
        }

        if (email == null || email.isBlank()) {
            throw new CampoObrigatorioException("Erro: O e-mail é obrigatório.");
        }

        if (documento == null || documento.isBlank()) {
            throw new CampoObrigatorioException(
                    "Erro: O " + rotuloDocumento + " é obrigatório."
            );
        }

        if (senha == null || senha.isBlank()) {
            throw new CampoObrigatorioException("Erro: A senha é obrigatória.");
        }
    }

    private void validarEmail(String email) {
        if (!email.matches("^[\\w.%+-]+@[\\w.-]+\\.[A-Za-z]{2,}$")) {
            throw new EmailInvalidoException("Erro: E-mail inválido.");
        }
    }

    private void validarSenha(String senha) {
        if (senha.length() < 8
                || !senha.matches(".*[A-Z].*")
                || !senha.matches(".*\\d.*")
                || !senha.matches(".*[^A-Za-z0-9].*")) {
            throw new SenhaInvalidaException(
                    "Erro: A senha deve ter 8 ou mais caracteres, com letra maiúscula, número e símbolo."
            );
        }
    }

    private void garantirEmailLivre(String email) {
        if (compradorDAO.buscarPorEmail(email) != null
                || vendedorDAO.buscarPorEmail(email) != null) {
            throw new EmailJaCadastradoException(
                    "Erro: Já existe um utilizador registado com este e-mail."
            );
        }
    }

    private String apenasDigitos(String valor) {
        return valor == null ? null : valor.replaceAll("\\D", "");
    }

    private boolean cpfValido(String cpf) {
        if (cpf == null || !cpf.matches("\\d{11}")) {
            return false;
        }

        if (cpf.chars().distinct().count() == 1) {
            return false;
        }

        return cpf.charAt(9) - '0' == calcularDigito(cpf, 9)
                && cpf.charAt(10) - '0' == calcularDigito(cpf, 10);
    }

    private int calcularDigito(String cpf, int quantidade) {
        int soma = 0;
        int peso = quantidade + 1;

        for (int i = 0; i < quantidade; i++) {
            soma += (cpf.charAt(i) - '0') * peso;
            peso--;
        }

        int resto = soma % 11;
        return resto < 2 ? 0 : 11 - resto;
    }

    private boolean cnpjValido(String cnpj) {
        if (cnpj == null || !cnpj.matches("\\d{14}")) {
            return false;
        }

        if (cnpj.chars().distinct().count() == 1) {
            return false;
        }

        return cnpj.charAt(12) - '0' == calcularDigitoCnpj(cnpj, 12)
                && cnpj.charAt(13) - '0' == calcularDigitoCnpj(cnpj, 13);
    }

    private int calcularDigitoCnpj(String cnpj, int quantidade) {
        int soma = 0;
        int peso = quantidade - 7;

        for (int i = 0; i < quantidade; i++) {
            soma += (cnpj.charAt(i) - '0') * peso;
            peso--;

            if (peso < 2) {
                peso = 9;
            }
        }

        int resto = soma % 11;
        return resto < 2 ? 0 : 11 - resto;
    }
}
