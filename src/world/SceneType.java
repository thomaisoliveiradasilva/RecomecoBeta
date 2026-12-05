package world;

public enum SceneType {

	WORLD_MAP,
	PIER,
	BEACHCOQUEIRAL,
	BEACHPEQUENA,
	PONTADEPEDRA,
	FOREST_BAMBU,
	VILLAGE1,
	SOB_A_PONTE,
	FLORESTA;

	boolean temAcessoPelaDireita() {
		return switch (this) {
			case BEACHCOQUEIRAL, BEACHPEQUENA, PONTADEPEDRA, FOREST_BAMBU, FLORESTA -> true;
			default -> false;
		};
	}
}
