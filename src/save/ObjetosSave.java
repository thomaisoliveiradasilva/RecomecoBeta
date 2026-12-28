package save;

import objetos.*;
import objetos.arvores.*;
import construcao.*;
import veiculos.Carroca;
import java.util.List;
import java.util.ArrayList;

// REGISTRO EXPLÍCITO DOS TIPOS SUPORTADOS PELO SAVE.
public final class ObjetosSave {
	private ObjetosSave() {
	}

	private static final graficos.Spritsheet FOLHA = new graficos.Spritsheet("/res/Spritesheetudo1.0.png");
	private static final graficos.Spritsheet ARVORES = new graficos.Spritsheet("/res/arvores/arvores_anin.png");

	public static String tipo(Objeto o) {
		if (o.getClass() == Alcapao.class) return "ALCAPAO";
		if (o.getClass() == Tocha.class) return "TOCHA";
		if (o.getClass() == Lampiao.class) return "LAMPIAO";
		if (o.getClass() == Amolador.class) return "AMOLADOR";
		if (o.getClass() == PortaInterior.class) return "PORTA_INTERIOR";
        if (o.getClass() == plataformaTiles.BlocoMadeira.class) return "BLOCO_MADEIRA";
        if (o.getClass() == plataformaTiles.CoberturaMadeira.class) return "COBERTURA_MADEIRA";
        if (o.getClass() == plataformaTiles.CoberturaMaquinas.class) return "COBERTURA_MAQUINAS";
        if (o.getClass() == plataformaTiles.BombaDagua.class) return "BOMBA_DAGUA";
        if (o.getClass() == plataformaTiles.Canteiro.class) return "CANTEIRO";
        if (o.getClass() == plataformaTiles.ProjetoJangada.class) return "PROJETO_JANGADA";
        if (o.getClass() == plataformaTiles.ForjaRustica.class) return "FORJA_RUSTICA";
        if (o instanceof Triturador triturador) return triturador.ehGrande() ? "TRITURADOR_GRANDE" : "TRITURADOR_PEQUENO";
        if (o.getClass() == PecaMadeira.class)
			return "PECA_MADEIRA";
		if (o.getClass() == ArvoreQuadrada.class)
			return "ARVORE";
		if (o.getClass() == Toco.class)
			return "TOCO";
		if (o.getClass() == Pedra.class)
			return "PEDRA";
		if (o.getClass() == Bambu.class)
			return "BAMBU";
		if (o.getClass() == Caixa.class)
			return "CAIXA";
		if (o.getClass() == Balde.class)
			return "BALDE";
		if (o.getClass() == Poco.class)
			return "POCO";
		if (o.getClass() == Ponte.class)
			return "PONTE";
		if (o.getClass() == Barco.class)
			return "BARCO";
		if (o.getClass() == Carroca.class)
			return "CARROCA";
		if (o.getClass() == ArmarioLivros.class) return "ARMARIO_LIVROS";
		if (o.getClass() == Bau.class)
			return "BAU";
		if (o.getClass() == MesaMarceneiro.class) {
			return "BANCADA_MARCENEIRO";
		}
		if (o.getClass() == MesaEstudos.class)
			return "MESA_ESTUDOS";
		if (o.getClass() == Escada.class)
			return "ESCADA";
		if (o.getClass() == Longarina.class)
			return "LONGARINA";
		if (o.getClass() == SerraCircular.class)
			return "SERRA";
		if (o.getClass() == ProjetoCarroca.class)
			return "PROJETO_CARROCA";
		if (o instanceof Galpao) return "GALPAO";
		if (o.getClass() == CasaDeMadeiraRustica.class)
			return "CASA";
		if (o.getClass() == MesaFerreiro.class) {
			return "MESA_FERREIRO";
		}

		if (o.getClass() == Fornalha.class) {
			return "FORNALHA";
		}
		throw new IllegalArgumentException("Tipo sem suporte no save: " + o.getClass().getName());
	}

	public static void salvar(DadosSave d, String c, Objeto objeto) {
		d.texto(c + ".tipoObjeto", tipo(objeto));
		objeto.salvarEstado(d, c);
	}

	public static void salvarLista(DadosSave d, String c, List<? extends Objeto> objetos) {
		d.inteiro(c + ".quantidade", objetos.size());
		for (int i = 0; i < objetos.size(); i++)
			salvar(d, c + "." + i, objetos.get(i));
	}

	public static Objeto ler(DadosSave d, String c, world.Scene cena, ContextoMundo contexto) {
		contexto.entrar();
		try {
			Objeto objeto = switch (d.texto(c + ".tipoObjeto")) {
			case "PECA_MADEIRA" -> new PecaMadeira(0, 0,
					items.TipoItem.valueOf(d.texto(c + ".tipoPeca")));
			case "ARVORE" -> new ArvoreQuadrada(0, 0, 160, 112, null);
			case "TOCO" -> new Toco(0, 0, ARVORES.getSprite(32 + 16 * 160 + 48, 96, 17, 16));
			case "PEDRA" -> new Pedra(0, 0, d.contem(c + ".veio")
					? Pedra.Veio.valueOf(d.texto(c + ".veio")) : Pedra.Veio.COMUM);
			case "BAMBU" -> new Bambu(0, 0, 16, 192, FOLHA.getSprite(368, 80, 16, 208));
			case "CAIXA" -> new Caixa(0, 0, 16, 16, FOLHA.getSprite(16, 416, 16, 16));
			case "BALDE" -> new Balde(0, 0, 16, 16, FOLHA.getSprite(112, 176, 16, 16));
			case "POCO" -> new Poco(0, 0, 64, 16, FOLHA.getSprite(192, 240, 64, 16));
			case "PONTE" -> new Ponte(0, 0, 112, 48, FOLHA.getSprite(256, 224, 112, 64));
			case "BARCO" -> new Barco(0, 0, 112, 49, FOLHA.getSprite(400, 112, 208, 112));
			case "CARROCA" -> new Carroca(0, 0);
			case "BLOCO_MADEIRA" -> new plataformaTiles.BlocoMadeira(0, 0, cena);
			case "COBERTURA_MADEIRA" -> new plataformaTiles.CoberturaMadeira(0, 0, cena);
			case "COBERTURA_MAQUINAS" -> new plataformaTiles.CoberturaMaquinas(0, 0, cena);
			case "BOMBA_DAGUA" -> new plataformaTiles.BombaDagua(0, 0, cena);
			case "CANTEIRO" -> new plataformaTiles.Canteiro(0, 0, cena);
			case "PROJETO_JANGADA" -> new plataformaTiles.ProjetoJangada(0, 0, cena);
			case "FORJA_RUSTICA" -> new plataformaTiles.ForjaRustica(0, 0, cena);
			case "TRITURADOR_PEQUENO" -> new Triturador(0, 0, false);
			case "TRITURADOR_GRANDE" -> new Triturador(0, 0, true);
            case "PORTA_INTERIOR" -> new PortaInterior(0, 0);
            case "ALCAPAO" -> new Alcapao(0, 0);
            case "TOCHA" -> new Tocha(0, 0);
            case "LAMPIAO" -> new Lampiao(0, 0);
            case "AMOLADOR" -> new Amolador(0, 0);
            case "BAU" -> new Bau(0, 0);
            case "ARMARIO_LIVROS" -> new ArmarioLivros(0, 0);
			case "BANCADA_MARCENEIRO" -> new MesaMarceneiro(0, 0);
			case "MESA_ESTUDOS" -> new MesaEstudos(0, 0);
			case "ESCADA" -> new Escada(0, 0);
			case "LONGARINA" -> new Longarina(0, 0);
			case "SERRA" -> new SerraCircular(0, 0);
			case "PROJETO_CARROCA" -> new ProjetoCarroca(0, 0);
			case "GALPAO" -> new Galpao(0, 0);
			case "CASA" -> new CasaDeMadeiraRustica(0, 0);
			case "MESA_FERREIRO" -> new MesaFerreiro(0, 0);
			case "FORNALHA" -> new Fornalha(0, 0);
			default -> throw new IllegalArgumentException("Tipo de objeto desconhecido.");
			};
			objeto.carregarEstado(d, c, cena, contexto);
			contexto.registrar(objeto);
			return objeto;
		} finally {
			contexto.sair();
		}
	}

	public static <T extends Objeto> T lerComo(DadosSave d, String c, Class<T> tipo, world.Scene cena,
			ContextoMundo contexto) {
		Objeto objeto = ler(d, c, cena, contexto);
		if (!tipo.isInstance(objeto))
			throw new IllegalArgumentException("Tipo inválido na lista: " + c);
		return tipo.cast(objeto);
	}

	public static <T extends Objeto> List<T> lerLista(DadosSave d, String c, Class<T> tipo, world.Scene cena,
			ContextoMundo contexto, int limite) {
		int total = d.intervalo(c + ".quantidade", 0, limite);
		List<T> lista = new ArrayList<>();
		for (int i = 0; i < total; i++)
			lista.add(lerComo(d, c + "." + i, tipo, cena, contexto));
		return lista;
	}

	public static void validarConstrucao(String estado, boolean materiais, int golpes, int maximo) {
		boolean ok = switch (estado) {
		case "RECEBENDO_MATERIAL" -> !materiais && golpes == 0;
		case "CONSTRUINDO" -> materiais && golpes < maximo;
		case "PRONTA" -> materiais && golpes == maximo;
		default -> false;
		};
		if (!ok)
			throw new IllegalArgumentException("Progresso de construção inconsistente.");
	}

	public static void validarProduto(items.TipoItem tipo) {
		switch (tipo) {
		case MADEIRA, MADEIRA_FINA, BARROTE_PEQUENO, BARROTE, BARROTE_GRANDE, TABUA, LINHA, COLUNA, LENHA -> {
		}

		default -> throw new IllegalArgumentException("Produto de serra inválido.");
		}
	}
}
