package itens.materiais;

import items.ItemColetavel;
import items.TipoItem;

public class ItemMadeira extends ItemColetavel{

	public ItemMadeira(int x, int y) {
		
		// DEFINE ESSE OBJETO DO CENÁRIO COMO UMA MADEIRA COLETÁVEL.
		super(x, y, TipoItem.MADEIRA);
		
	}

}
