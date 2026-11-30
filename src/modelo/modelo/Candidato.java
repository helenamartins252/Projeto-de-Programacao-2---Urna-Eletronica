package modelo;

public class Candidato extends Eleitor {
    private int numero;
    private String cargo;
    private String partido;
    private String foto;

    /** Cria um candidato novo (jaVotou falso). */
    public Candidato(String nome, String cpf, String tituloEleitor,
                     int numero, String cargo, String partido, String foto) {
        this(nome, cpf, tituloEleitor, false, numero, cargo, partido, foto);
    }

    /** Recria o candidato com o estado que estava gravado no banco. */
    public Candidato(String nome, String cpf, String tituloEleitor, boolean jaVotou,
                     int numero, String cargo, String partido, String foto) {
        super(nome, cpf, tituloEleitor, jaVotou);
        if (numero <= 0) {
            throw new IllegalArgumentException("O número do candidato deve ser maior que zero.");
        }
        if (cargo == null || cargo.isBlank()) {
            throw new IllegalArgumentException("O cargo não pode ficar vazio.");
        }
        if (partido == null || partido.isBlank()) {
            throw new IllegalArgumentException("O partido não pode ficar vazio.");
        }
        this.numero = numero;
        this.cargo = cargo.trim();
        this.partido = partido.trim();
        this.foto = foto;
    }

    public int getNumero() {
        return numero;
    }

    public String getCargo() {
        return cargo;
    }

    public String getPartido() {
        return partido;
    }

    public String getFoto() {
        return foto;
    }

    @Override
    public String getPapel() {
        return "Candidato";
    }

    /** O número é único no banco, então ele identifica o candidato. */
    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Candidato)) {
            return false;
        }
        return numero == ((Candidato) o).numero;
    }

    @Override
    public int hashCode() {
        return Integer.hashCode(numero);
    }

    @Override
    public String toString() {
        return getNome() + " (" + numero + ") - " + cargo + " - " + partido;
    }
}
