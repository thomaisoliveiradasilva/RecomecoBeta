package world;

import entidades.Entity;

public class Gravity {

	// FORÇA DA GRAVIDADE
	public static final double GRAVITY = 0.25;
	// VELOCIDADE MÁXIMA DA QUEDA
	public static final double MAX_FALL_SPEED = 5.0;

	public static void aplicarNaAgua(Entity entidade) {
		entidade.vy = (entidade.vy + GRAVITY) * 0.85;
		entidade.y += entidade.vy;
	}

	
	// METOD QUE APLICA GRAVIDADE EM UMA ENTIDADE
	public static void apply(Entity entity) {
// A ESCALADA CONTROLA O EIXO Y; NÃO APLIQUE GRAVIDADE AO MESMO TEMPO.
if (entity instanceof entidades.Player jogador && jogador.estaNaEscada())
    return;

		
		if (entity instanceof entidades.Player player) player.prepararFisicaPulo();
		entity.vy += GRAVITY;
		
		// LIMITA A VELOCIDADE DA QUEDA	
		if (entity.vy > MAX_FALL_SPEED) {
			entity.vy = MAX_FALL_SPEED;
		}
		
		// MOVE A ENTIDADE
		entity.y += entity.vy;
	}
}
