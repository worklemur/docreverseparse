package ru.docflow.service.pdf;

public class PdfPageImage {

    private int pageIndex;
    private float widthPt;
    private float heightPt;
    private int dpi;
    private String pngBase64;

    public PdfPageImage() {
    }

    public int getPageIndex() {
        return pageIndex;
    }

    public void setPageIndex(int pageIndex) {
        this.pageIndex = pageIndex;
    }

    public float getWidthPt() {
        return widthPt;
    }

    public void setWidthPt(float widthPt) {
        this.widthPt = widthPt;
    }

    public float getHeightPt() {
        return heightPt;
    }

    public void setHeightPt(float heightPt) {
        this.heightPt = heightPt;
    }

    public int getDpi() {
        return dpi;
    }

    public void setDpi(int dpi) {
        this.dpi = dpi;
    }

    public String getPngBase64() {
        return pngBase64;
    }

    public void setPngBase64(String pngBase64) {
        this.pngBase64 = pngBase64;
    }
}
