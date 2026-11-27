package lichforge.dto;

public interface DropMobItemResponse {

    String getNomeMob();

    String getNomeItem();

    Double getChanceDrop();

    Integer getQtdMinima();

    Integer getQtdMaxima();

    String getTipoLoot();
}