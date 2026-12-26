package ma.emsi.campusacces.data.model;

import com.google.gson.annotations.SerializedName;

public class ConfigIaModel {
    @SerializedName("_id")
    private String id;
    @SerializedName("double_presence")
    private DoublePresence doublePresence;
    @SerializedName("tentatives_repetees")
    private TentativesRepetees tentativesRepetees;
    @SerializedName("pic_frequentation")
    private PicFrequentation picFrequentation;

    public String getId() { return id; }
    public DoublePresence getDoublePresence() { return doublePresence; }
    public TentativesRepetees getTentativesRepetees() { return tentativesRepetees; }
    public PicFrequentation getPicFrequentation() { return picFrequentation; }

    public static class DoublePresence {
        @SerializedName("vitesse_marche_m_s")
        private double vitesseMarcheMS;

        public double getVitesseMarcheMS() { return vitesseMarcheMS; }
    }

    public static class TentativesRepetees {
        @SerializedName("max_refus")
        private int maxRefus;
        @SerializedName("fenetre_min")
        private int fenetreMin;

        public int getMaxRefus() { return maxRefus; }
        public int getFenetreMin() { return fenetreMin; }
    }

    public static class PicFrequentation {
        @SerializedName("z_score")
        private double zScore;

        public double getZScore() { return zScore; }
    }
}
