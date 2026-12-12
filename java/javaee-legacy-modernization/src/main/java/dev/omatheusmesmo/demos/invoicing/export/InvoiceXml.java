package dev.omatheusmesmo.demos.invoicing.export;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlAttribute;
import jakarta.xml.bind.annotation.XmlElement;
import jakarta.xml.bind.annotation.XmlElementWrapper;
import jakarta.xml.bind.annotation.XmlRootElement;
import jakarta.xml.bind.annotation.XmlType;

@XmlRootElement(name = "invoice")
@XmlAccessorType(XmlAccessType.FIELD)
@XmlType(propOrder = {"customer", "issueDate", "lines", "subtotal", "discount", "total"})
public class InvoiceXml {

    @XmlAttribute
    String reference;

    String customer;

    String issueDate;

    @XmlElementWrapper(name = "lines")
    @XmlElement(name = "line")
    List<Line> lines = new ArrayList<Line>();

    BigDecimal subtotal;

    BigDecimal discount;

    BigDecimal total;

    @XmlAccessorType(XmlAccessType.FIELD)
    public static class Line {

        @XmlAttribute
        String sku;

        @XmlAttribute
        int quantity;

        @XmlAttribute
        BigDecimal unitPrice;

        @XmlAttribute
        BigDecimal amount;
    }
}
