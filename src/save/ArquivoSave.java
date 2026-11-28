package save;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Properties;

public final class ArquivoSave {

	private static final String VERSAO = "1";

	// LOCAL FIXO: NÃO DEPENDE DA PASTA DE EXECUÇÃO DO ECLIPSE.
	private static final Path PASTA = Path.of(System.getProperty("user.home"), "ConquistaDoParaiso", "saves");

	private static final Path ARQUIVO =
             PASTA.resolve("mundo.save");

	private static final Path BACKUP = PASTA.resolve("mundo.backup");

	private ArquivoSave() {
	}

	public static void gravar(Properties dados) throws IOException {
		Files.createDirectories(PASTA);

		// TRABALHA COM UMA CÓPIA DOS DADOS RECEBIDOS.
		Properties conteudo = new Properties();
		conteudo.putAll(dados);
		conteudo.setProperty("save.versao", VERSAO);

		Path temporario = Files.createTempFile(PASTA, "mundo-", ".tmp");

		try {
			try (OutputStream saida = Files.newOutputStream(temporario)) {
				conteudo.store(saida, "Conquista do Paraiso");
			}

			// CONFERE SE O NOVO ARQUIVO PODE SER LIDO.
			lerArquivo(temporario);

			if (Files.exists(ARQUIVO)) {
				// PRESERVA SOMENTE UM SAVE ANTERIOR LEGÍVEL.
				try {
					lerArquivo(ARQUIVO);
					Files.copy(ARQUIVO, BACKUP, StandardCopyOption.REPLACE_EXISTING);
				} catch (IOException erro) {
					// MANTÉM O BACKUP ANTERIOR SE O SAVE ESTIVER INVÁLIDO.
				}
			}

			try {
				Files.move(temporario, ARQUIVO, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
			} catch (AtomicMoveNotSupportedException erro) {
				Files.move(temporario, ARQUIVO, StandardCopyOption.REPLACE_EXISTING);
			}
		} finally {
			Files.deleteIfExists(temporario);
		}
	}

	public static Properties carregar() throws IOException {
		if (!Files.exists(ARQUIVO) && !Files.exists(BACKUP)) {
			return null; // PRIMEIRA EXECUÇÃO: COMEÇA UM NOVO JOGO.
		}

		try {
			return lerArquivo(ARQUIVO);
		} catch (IOException erroPrincipal) {
			try {
				return lerArquivo(BACKUP);
			} catch (IOException erroBackup) {
				erroPrincipal.addSuppressed(erroBackup);
				throw erroPrincipal;
			}
		}
	}

	private static Properties lerArquivo(Path caminho) throws IOException {

		Properties dados = new Properties();

		try (InputStream entrada = Files.newInputStream(caminho)) {
			dados.load(entrada);
		} catch (IllegalArgumentException erro) {
			throw new IOException("Arquivo de save inválido.", erro);
		}

		if (!VERSAO.equals(dados.getProperty("save.versao"))) {
			throw new IOException("Versão de save incompatível.");
		}

		return dados;
	}
}