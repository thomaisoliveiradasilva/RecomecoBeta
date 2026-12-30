package inventario;

// CEREBRO QUE CONTROLA O CURSOR
public class InventoryCursor {

	private InventoryArea area;
	private int categoria;
	private BackpackGrid mochila;
	private EquipmentGrid equipamentos;
	private LGrid gradeL;
	private Hotbar hotbar;
	private boolean modoCriar;
	private final ConstructionGrid construcoes = new ConstructionGrid();
	private final CatalogoEstudos catalogo = new CatalogoEstudos();

	// CONTRUTOR
	public InventoryCursor(BackpackGrid mochila, EquipmentGrid equipamentos, LGrid lateral, Hotbar hotbar) {

		this.mochila = mochila;
		this.equipamentos = equipamentos;
		this.gradeL = lateral;
		this.hotbar = hotbar;

		area = InventoryArea.CATEGORIAS;
		categoria = 0;

	}

	// MOVIMENTAÇÃO

	public void cima() {

		// NO INÍCIO DE CIMA():
		if (moverCriar(0, -1))
			return;

		switch (area) {

		case CATEGORIAS:

			if (categoria > 0) {

				categoria--;

			}

			break;

		case MOCHILA:

			if (mochila.getLinha() > 0) {

				mochila.cima();

			} else {
				// CHEGOU NA PRIMERIA LINHA DA MOCHILA VAI PARA OS SLOT CORRESPONDENTE DA HOTBAR

				hotbar.setIndice(mochila.getColuna());
				area = InventoryArea.HOTBAR;

			}

			break;

		case EQUIPAMENTOS:

			if (equipamentos.getLinhas() > 0) {

				equipamentos.cima();

				// CHEGOU NO TOPO VOLTA PARA A MESMA LINHA MANTENDO A MESMA COLUNA
			} else {

				equipamentos.setLinha(EquipmentGrid.LINHAS - 1);
				equipamentos.setColuna(equipamentos.getColuna());

			}

			break;

		case LATERAL:

			/*
			 * SE ESTIVER NO ÚLTIMO SLOT AZUL DA HOTIZONTAL VOLTA PARA O ÚLTIOM SLOT VERLHJO
			 * DA VERTICAL
			 */
			if (gradeL.getLinha() != 0 && gradeL.getColuna() == 4) {

				gradeL.setLinha(0);
				gradeL.setColuna(4);
			}

			// SE ESTIVER NA PARTE VERTICAL EM L
			else if (gradeL.getLinha() == 0) {

				// SE NÃO ESTIVER NO TOPO, SOBE UM SLOT
				if (gradeL.getColuna() > 0) {

					gradeL.setColuna(gradeL.getColuna() - 1);
				} else {

					// CHEGOU NO TOPO DA LATERAL
					gradeL.setLinha(1);
					gradeL.setColuna(4);

				}

			}
			// SE ESTIVER NO OUTROS SLOTS AZUIS VAI PARA O ÚLTIMO SLOT DOS EQUIPAMENTOS

			else {

				// SE SLOT AZUL 0,1 E 2 VÃO PARA A COLUNA 0 , LINHA 1
				if (gradeL.getColuna() < 3) {

					equipamentos.setColuna(0);
					equipamentos.setLinha(2);
				}

				// SE SLOT AZUL 3 ESTIVER PARA A COLUNA 1 LINHA 2
				else if (gradeL.getColuna() == 3) {

					equipamentos.setColuna(1);
					equipamentos.setLinha(2);
				}

				area = InventoryArea.EQUIPAMENTOS;
			}

			break;

		case DESCRICAO:

			area = InventoryArea.MOCHILA;

			break;

		case HOTBAR:

			// ALINHA A HOTBAR COM A COLUNA DA MOCHILA
			if (hotbar.getIndice() <= 4) {

				mochila.setLinha(5);
				mochila.setColuna(hotbar.getIndice());
				area = InventoryArea.MOCHILA;

				// ALINHA A HOTBAR COM OS SLOTS AZUIS
			} else {
				gradeL.setLinha(1);
				gradeL.setColuna(hotbar.getIndice() - 5);
				area = InventoryArea.LATERAL;
			}

			break;

		}
	}

	public void baixo() {

		// NO INÍCIO DE BAIXO():
		if (moverCriar(0, 1))
			return;

		switch (area) {

		case CATEGORIAS:

			if (categoria < InventoryCategory.values().length - 1) {

				categoria++;

			}

			break;

		case MOCHILA:

			// SE ESTIVER NA ÚLTIMA LINHA DA CMOHICLA VAI PARA A HOTBAR ALINHANDO OS SLOTS
			if (mochila.getLinha() < BackpackGrid.LINHAS - 1) {

				mochila.baixo();

			} else {
				// CHEGOU NA ÚLTIMA LINHA DA MOCHILA COLUNA DA MOCHILA DEFINE O ÍNDICE DA HOTBAR
				hotbar.setIndice(mochila.getColuna());
				area = InventoryArea.HOTBAR;

			}

			break;

		case EQUIPAMENTOS:

			if (equipamentos.getLinhas() < EquipmentGrid.LINHAS - 1) {

				equipamentos.baixo();

			} else {

				/*
				 * SAI DO EQUIPAMENTO E ENTRA NA PARTE VERTICAL DO L
				 */
				if (equipamentos.getColuna() == 0) {
					gradeL.setLinha(1);
					gradeL.setColuna(2);
				}

				// SE ESTIVER NA COLUNA 1 VAI PARA O SLOT AZUL 3 DA HORIZONTAL
				else {
					gradeL.setLinha(1);
					gradeL.setColuna(3);
				}

				area = InventoryArea.LATERAL;
			}

			break;

		case LATERAL:

			/*
			 * PARTE VERTICAL DO L
			 */
			if (gradeL.getLinha() == 0) {

				if (gradeL.getColuna() < 4) {

					// DESCE PELO SLOT VERMELHOR
					gradeL.setColuna(gradeL.getColuna() + 1);

				} else {

					// CHEGOU NO TOPO DA LATERAL
					gradeL.setLinha(1);
					gradeL.setColuna(4);

				}

			}

			// ESTA NA PARTE HORIZONTAL AZUL
			else {

				hotbar.setIndice(gradeL.getColuna() + 5);
				// ESTÁ NO ÚLTIMO SLOT AZUL VAI PARA O ÚLTIMO SLOT DA HOTBAR
				area = InventoryArea.HOTBAR;
			}

			/*
			 * PARTE HORIZONTAL
			 * 
			 */

			break;

		case DESCRICAO:
			area = InventoryArea.HOTBAR;

			break;

		case HOTBAR:

			// ALINHA A HOTBAR COM A COLUNA DA MOCHILA
			if (hotbar.getIndice() <= 4) {

				mochila.setLinha(0);
				mochila.setColuna(hotbar.getIndice());
				area = InventoryArea.MOCHILA;

				// ALINHA A HOTBAR COM OS SLOTS AZUIS
			} else {
				gradeL.setLinha(1);
				gradeL.setColuna(hotbar.getIndice() - 5);
				area = InventoryArea.LATERAL;
			}

			break;

		}
	}

	public void esquerda() {

		// NO INÍCIO DE ESQUERDA():
		if (moverCriar(-1, 0))
			return;

		switch (area) {

		case CATEGORIAS:

			break;

		case MOCHILA:

			if (mochila.getColuna() > 0) {

				mochila.esquerda();

			}

			break;

		case EQUIPAMENTOS:

			if (equipamentos.getColuna() > 0) {

				equipamentos.esquerda();

			} else {

				/*
				 * VOLTA PARA A ÚLTIMA COLUNA DA MOCHILA NA MESMA LINHA
				 */
				mochila.setLinha(equipamentos.getLinhas());
				mochila.setColuna(BackpackGrid.COLUNAS - 1);

				area = InventoryArea.MOCHILA;

			}

			break;

		case LATERAL:

			/*
			 * PARTE VERTICAL DO L
			 */
			if (gradeL.getLinha() == 0) {

				/*
				 * LINHA 3 E 4 DO L
				 */
				if (gradeL.getColuna() == 4) {

					/*
					 * VOLTA PARA O EQUIPAMENTO NA MESMA LINHA
					 */
					mochila.setLinha(gradeL.getColuna());
					mochila.setColuna(BackpackGrid.COLUNAS - 1);
					area = InventoryArea.MOCHILA;

				}

				// LINHA 0, 1 E 2 VOLTA PARA OS EQUIPAMENTOS

				else if (gradeL.getColuna() == 2) {

					equipamentos.setLinha(2);
					equipamentos.setColuna(1);
					area = InventoryArea.EQUIPAMENTOS;

				}

				// COLUNA 2 VAI PARA O SLOT 3 DO EQUIPAMENTO
				else if (gradeL.getColuna() == 3) {

					mochila.setLinha(3);
					mochila.setColuna(BackpackGrid.COLUNAS - 1);
					area = InventoryArea.MOCHILA;
				}

				// COLUNA 0 VAI PARA 0 SLOT 2 DO EQUIPAMENTO
				else if (gradeL.getColuna() == 0) {

					equipamentos.setLinha(0);
					equipamentos.setColuna(1);
					area = InventoryArea.EQUIPAMENTOS;

				}
				/*
				 * COLUNA 1
				 */

				else {

					equipamentos.setLinha(1);
					equipamentos.setColuna(1);
					area = InventoryArea.EQUIPAMENTOS;
				}
			}

			else {

				// PARTE HORIZONTAL DO L

				if (gradeL.getColuna() > 0) {

					gradeL.esquerda();

				}

				else {

					/*
					 * SLOT 0 DA PARTE HORIZONTAL
					 * 
					 * VOLTA PARA O FIM DA PARTE VERTICAL
					 */
					mochila.setLinha(5);
					mochila.setColuna(BackpackGrid.COLUNAS - 1);
					area = InventoryArea.MOCHILA;

				}

			}

			break;

		case DESCRICAO:

			area = InventoryArea.MOCHILA;

			break;

		case HOTBAR:

			if (hotbar.getIndice() > 0) {
				hotbar.esquerda();

			} else {
				hotbar.setIndice(9);
			}

			break;

		}
	}

	// DIREITA

	public void direita() {

		// NO INÍCIO DE DIREITA():
		if (moverCriar(1, 0))
			return;

		switch (area) {

		case CATEGORIAS:

			area = InventoryArea.MOCHILA;

			break;

		case MOCHILA:

			/*
			 * AINDA ESTÁ DENTRO DA MOCHILA
			 */
			if (mochila.getColuna() < BackpackGrid.COLUNAS - 1) {

				mochila.direita();

			}

			else {

				int linha = mochila.getLinha();

				/*
				 * LINHAS 0, 1 E 2 ENTRAM NOS EQUIPAMENTOS
				 */
				if (linha < EquipmentGrid.LINHAS) {

					equipamentos.setLinha(linha);
					equipamentos.setColuna(0);

					area = InventoryArea.EQUIPAMENTOS;

				}

				/*
				 * LINHAS 3, 4 ENTRAM NO L
				 */
				else if (linha < BackpackGrid.LINHAS - 1) {

					gradeL.setLinha(0);
					gradeL.setColuna(linha);
					area = InventoryArea.LATERAL;

				}

				else {
					gradeL.setLinha(1);
					gradeL.setColuna(0);
					area = InventoryArea.LATERAL;

				}
			}

			break;

		case EQUIPAMENTOS:

			/*
			 * COLUNA 0 → COLUNA 1
			 */
			if (equipamentos.getColuna() < EquipmentGrid.COLUNAS - 1) {

				equipamentos.direita();

			}

			else {

				/*
				 * CHEGOU NO CANTO DIREITO
				 *
				 * ENTRA NO L MANTENDO A LINHA
				 */
				gradeL.setLinha(0);
				gradeL.setColuna(equipamentos.getLinhas());

				area = InventoryArea.LATERAL;

			}

			break;

		case LATERAL:

			/*
			 * PARTE VERTICAL
			 */
			if (gradeL.getLinha() == 0) {

				// DIREITA NO VERTICAL ENTRA NA PARTE HORIZONTAL
				if (gradeL.getColuna() == 5) {

					gradeL.setLinha(5);
					gradeL.setColuna(0);

				}

			}

			/*
			 * PARTE HORIZONTAL
			 */
			else {

				if (gradeL.getColuna() < 4) {

					gradeL.direita();
				}

			}

			break;

		case DESCRICAO:

			break;

		case HOTBAR:

			if (hotbar.getIndice() < hotbar.capacidade() - 1) {
				hotbar.direita();

			} else {
				hotbar.setIndice(0);
			}

			break;

		}
	}

	// CONTROLA A NAVEGAÇÃO NA CATEGORIA CRIAR.
	private boolean moverCriar(int dx, int dy) {
		if (!modoCriar) {
			return false;
		}

		switch (area) {

		case CATEGORIAS:
			if (dy != 0) {
				categoria = Math.max(0, Math.min(InventoryCategory.values().length - 1, categoria + dy));
			}

			if (dx > 0) {
				area = InventoryArea.CATALOGO;
			}

			break;

		case CATALOGO:
			int coluna = catalogo.coluna();
			int linha = catalogo.linha();
			if (dx < 0 && coluna == 0) {
				area = InventoryArea.CATEGORIAS;
			} else if (dx > 0 && coluna == catalogo.ultimaColuna(linha)) {
				construcoes.setColuna(0);
				construcoes.setLinha(linha);
				area = InventoryArea.CONSTRUCOES;
			} else if (linha + dy < 0 || linha + dy >= catalogo.linhas()) {
				if (catalogo.mudarPagina(dy)) {
					int destino = dy < 0 ? catalogo.linhas() - 1 : 0;
					catalogo.selecionar(Math.min(coluna, catalogo.ultimaColuna(destino)), destino);
					break;
				}
				hotbar.setIndice(Math.min(ConstructionGrid.COLUNAS - 1, coluna));
				area = InventoryArea.HOTBAR;
			} else {
				catalogo.selecionar(Math.min(coluna + dx, catalogo.ultimaColuna(linha + dy)), linha + dy);
			}

			break;

		case CONSTRUCOES:

			// Volta para o último item da linha do catálogo.
			if (dx < 0 && construcoes.getColuna() == 0) {
				int linhaCatalogo = Math.min(construcoes.getLinha(), catalogo.linhas() - 1);
				catalogo.selecionar(catalogo.ultimaColuna(linhaCatalogo), linhaCatalogo);
				area = InventoryArea.CATALOGO;

				// VAI PARA A HOTBAR PELA PRIMEIRA OU ÚLTIMA LINHA.
			} else if ((dy < 0 && construcoes.getLinha() == 0)
					|| (dy > 0 && construcoes.getLinha() == ConstructionGrid.LINHAS - 1)) {

				// AS CINCO COLUNAS CORRESPONDEM AOS ÍNDICES 5 A 9.
				hotbar.setIndice(ConstructionGrid.COLUNAS + construcoes.getColuna());

				area = InventoryArea.HOTBAR;

			} else {
				construcoes.setColuna(construcoes.getColuna() + dx);
				construcoes.setLinha(construcoes.getLinha() + dy);
			}

			break;

		case HOTBAR:

			// MOVIMENTA ENTRE OS DEZ SLOTS DA HOTBAR.
			if (dx != 0) {
				hotbar.setIndice(Math.floorMod(hotbar.getIndice() + dx, hotbar.capacidade()));
			}

			// CIMA VOLTA PARA A ÚLTIMA LINHA.
			// BAIXO VOLTA PARA A PRIMEIRA LINHA.
			if (dy != 0) {
				int indice = hotbar.getIndice();

				if (indice < ConstructionGrid.COLUNAS) {
					int linhaCatalogo = dy < 0 ? catalogo.linhas() - 1 : 0;
					catalogo.selecionar(Math.min(indice, catalogo.ultimaColuna(linhaCatalogo)), linhaCatalogo);
					area = InventoryArea.CATALOGO;

				} else {

					// MANTÉM A COLUNA CORRESPONDENTE DAS RECEITAS.
					construcoes.setColuna(indice - ConstructionGrid.COLUNAS);

					construcoes.setLinha(dy < 0 ? ConstructionGrid.LINHAS - 1 : 0);

					area = InventoryArea.CONSTRUCOES;
				}
			}

			break;

		default:
			area = InventoryArea.CATALOGO;
			break;
		}

		return true;
	}

	public ConstructionGrid getConstrucoes() {
		return construcoes;
	}

	CatalogoEstudos getCatalogo() {
		return catalogo;
	}

	record Posicao(InventoryArea area, int coluna, int linha) {}

	Posicao posicao() {
		return switch (area) {
			case MOCHILA -> new Posicao(area, mochila.getColuna(), mochila.getLinha());
			case LATERAL -> new Posicao(area, gradeL.getColuna(), gradeL.getLinha());
			case EQUIPAMENTOS -> new Posicao(area, equipamentos.getColuna(), equipamentos.getLinhas());
			case HOTBAR -> new Posicao(area, hotbar.getIndice(), 0);
			default -> new Posicao(area, 0, 0);
		};
	}

	void restaurarPosicao(Posicao posicao) {
		switch (posicao.area()) {
			case MOCHILA, LATERAL, EQUIPAMENTOS, HOTBAR -> selecionarSlot(posicao.area(), posicao.coluna(), posicao.linha());
			default -> area = posicao.area();
		}
	}

	void focarCatalogo() {
		area = InventoryArea.CATALOGO;
	}

	// VOLTA PARA O TÍTULO DA ABA ATUAL.
	public void voltarParaCategorias(InventoryCategory categoriaAtual) {
		categoria = categoriaAtual.ordinal();
		area = InventoryArea.CATEGORIAS;
	}

	public void setModoCriar(boolean ativo) {
		modoCriar = ativo;

		// EVITA DEIXAR O CURSOR EM UMA ÁREA OCULTA AO TROCAR DE ABA.
		area = InventoryArea.CATEGORIAS;
	}

	void selecionarSlot(InventoryArea destino, int coluna, int linha) {
		switch (destino) {
			case MOCHILA -> {
				mochila.setColuna(coluna);
				mochila.setLinha(linha);
			}
			case EQUIPAMENTOS -> {
				equipamentos.setColuna(coluna);
				equipamentos.setLinha(linha);
			}
			case LATERAL -> {
				gradeL.setColuna(coluna);
				gradeL.setLinha(linha);
			}
			case HOTBAR -> hotbar.setIndice(coluna);
			default -> throw new IllegalArgumentException("Área sem grade: " + destino);
		}
		area = destino;
	}

	public InventoryArea getArea() {

		return area;
	}

	public int getCategoria() {

		return categoria;
	}

	public BackpackGrid getMochila() {

		return mochila;
	}

	public EquipmentGrid getEquipamentos() {

		return equipamentos;
	}

	public LGrid getLateral() {

		return gradeL;
	}

	public Hotbar getHotbar() {

		return hotbar;
	}
}
