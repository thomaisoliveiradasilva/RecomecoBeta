package itens.materiais;

import items.ItemColetavel;
import items.TipoItem;

public class ItemCarvao extends ItemColetavel {

	public ItemCarvao(int x, int y) {
		
		// DEFINE ESTE OBJETO DO CENÁRIO COMO UM CARVÃO COLETÁVEL
		super(x, y, TipoItem.CARVAO);
	}
}
