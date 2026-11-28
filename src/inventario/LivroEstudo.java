package inventario;

enum LivroEstudo {
	MARCENARIA("Marcenaria", "Serra circular", 2),
	ENGENHARIA("Engenharia", "Carroça", 3),
	SIDERURGIA("Siderurgia", "Fornalha", construcao.Fornalha.RECEITA_CONSTRUTOR),
	AGRICULTURA("Agricultura", "", -1),
	ALQUIMIA("Alquimia", "", -1),
	PESCA("Pesca", "", -1),
	CONSTRUCAO("Construção", "Alçapão", construcao.Alcapao.RECEITA_CONSTRUTOR);

	final String nome;
	final String receita;
	final int idReceita;

	LivroEstudo(String nome, String receita, int idReceita) {
		this.nome = nome;
		this.receita = receita;
		this.idReceita = idReceita;
	}
}
