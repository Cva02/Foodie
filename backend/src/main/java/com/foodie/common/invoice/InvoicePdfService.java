
package com.foodie.common.invoice;

import com.foodie.customer.model.OrderEntity;
import com.foodie.customer.model.OrderItem;
import com.foodie.customer.model.Restaurant;
import com.foodie.customer.model.User;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;

import org.springframework.stereotype.Service;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

@Service
public class InvoicePdfService {

    private static final float PAGE_WIDTH = PDRectangle.A4.getWidth();
    private static final float PAGE_HEIGHT = PDRectangle.A4.getHeight();

    private static final float LEFT = 42;
    private static final float RIGHT = PAGE_WIDTH - 42;
    private static final float CONTENT_WIDTH = RIGHT - LEFT;

    private static final Color CHARCOAL = new Color(23, 26, 27);
    private static final Color CORAL = new Color(226, 55, 68);
    private static final Color LIGHT_BG = new Color(247, 247, 247);
    private static final Color BORDER = new Color(225, 225, 225);
    private static final Color MUTED = new Color(110, 110, 110);
    private static final Color WHITE = Color.WHITE;

    private static final PDType1Font NORMAL =
            new PDType1Font(Standard14Fonts.FontName.HELVETICA);

    private static final PDType1Font BOLD =
            new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD);

    private static final DateTimeFormatter DATE_FORMAT =
            DateTimeFormatter.ofPattern("dd MMM yyyy, hh:mm a")
                    .withZone(ZoneId.systemDefault());

    public byte[] generate(
            OrderEntity order,
            User customer,
            Restaurant restaurant) {

        try (PDDocument document = new PDDocument();
             ByteArrayOutputStream output = new ByteArrayOutputStream()) {

            InvoiceWriter writer = new InvoiceWriter(document);

            String orderNumber = "FD" + (10000 + order.getId());

            // Header
            writer.rect(0, PAGE_HEIGHT - 105, PAGE_WIDTH, 105, CHARCOAL);
            writer.text("FOODIE", LEFT, PAGE_HEIGHT - 48, BOLD, 27, WHITE);
            writer.text("ORDER INVOICE", LEFT, PAGE_HEIGHT - 70,
                    NORMAL, 10, new Color(220, 220, 220));

            writer.text("INVOICE", RIGHT - 95, PAGE_HEIGHT - 45,
                    BOLD, 15, WHITE);
            writer.text(orderNumber, RIGHT - 95, PAGE_HEIGHT - 66,
                    NORMAL, 11, WHITE);

            String date = order.getCreatedAt() == null
                    ? "N/A"
                    : DATE_FORMAT.format(order.getCreatedAt());

            writer.text("Order date: " + date, RIGHT - 175,
                    PAGE_HEIGHT - 88, NORMAL, 8, WHITE);

            float y = PAGE_HEIGHT - 135;

            // Restaurant and customer cards
            float cardGap = 14;
            float cardWidth = (CONTENT_WIDTH - cardGap) / 2;
            float cardHeight = 105;

            writer.rect(LEFT, y - cardHeight, cardWidth,
                    cardHeight, LIGHT_BG);
            writer.rect(LEFT + cardWidth + cardGap,
                    y - cardHeight, cardWidth, cardHeight, LIGHT_BG);

            writer.text("RESTAURANT", LEFT + 12, y - 19,
                    BOLD, 9, CORAL);

            writer.text(value(restaurant.getName()),
                    LEFT + 12, y - 39, BOLD, 11, CHARCOAL);

            writer.text("Area: " + value(restaurant.getArea()),
                    LEFT + 12, y - 57, NORMAL, 8, MUTED);

            writer.text("Cuisine: " + value(restaurant.getCuisines()),
                    LEFT + 12, y - 73, NORMAL, 8, MUTED);

            float customerX = LEFT + cardWidth + cardGap;

            writer.text("CUSTOMER", customerX + 12, y - 19,
                    BOLD, 9, CORAL);

            writer.text(value(customer.getName()),
                    customerX + 12, y - 39, BOLD, 11, CHARCOAL);

            writer.text("Email: " + value(customer.getEmail()),
                    customerX + 12, y - 57, NORMAL, 8, MUTED);

            writer.text("Phone: " + value(customer.getPhone()),
                    customerX + 12, y - 73, NORMAL, 8, MUTED);

            y -= cardHeight + 15;

            // Delivery address
            writer.text("DELIVERY ADDRESS", LEFT, y,
                    BOLD, 9, CORAL);

            y -= 17;

            writer.text(value(order.getAddress()), LEFT, y,
                    NORMAL, 9, CHARCOAL);

            y -= 25;

            // Items table
            writer.text("ORDER ITEMS", LEFT, y,
                    BOLD, 12, CHARCOAL);

            y -= 17;

            drawTableHeader(writer, y);
            y -= 25;

            for (OrderItem item : order.getItems()) {

                if (y < 100) {
                    writer.newPage();
                    y = PAGE_HEIGHT - 75;
                    drawTableHeader(writer, y);
                    y -= 25;
                }

                int lineTotal = item.getPrice() * item.getQty();

                String portion = item.getPortion() == null
                        || item.getPortion().isBlank()
                        ? ""
                        : item.getPortion().equalsIgnoreCase("HALF")
                            ? "Half "
                            : item.getPortion().equalsIgnoreCase("FULL")
                                ? "Full "
                                : item.getPortion() + " ";

                String itemName = portion + value(item.getName());

                writer.rect(LEFT, y - 13, CONTENT_WIDTH, 25,
                        new Color(250, 250, 250));

                writer.text(itemName, LEFT + 9, y - 4,
                        NORMAL, 9, CHARCOAL);

                writer.rightText(String.valueOf(item.getQty()),
                        405, y - 4, NORMAL, 9, CHARCOAL);

                writer.rightText(money(item.getPrice()),
                        475, y - 4, NORMAL, 9, CHARCOAL);

                writer.rightText(money(lineTotal),
                        RIGHT - 9, y - 4, BOLD, 9, CHARCOAL);

                y -= 27;
            }

            // Totals
            if (y < 205) {
                writer.newPage();
                y = PAGE_HEIGHT - 75;
            }

            y -= 8;
            writer.line(LEFT, y, RIGHT, y, BORDER);
            y -= 22;

            float labelX = RIGHT - 190;
            float valueX = RIGHT - 10;

            drawTotal(writer, "Item Subtotal",
                    money(order.getItemTotal()), labelX, valueX, y);
            y -= 19;

            drawTotal(writer, "Discount",
                    "-" + money(order.getDiscount()), labelX, valueX, y);
            y -= 19;

            drawTotal(writer, "Coupon",
                    value(order.getCouponCode()), labelX, valueX, y);
            y -= 19;

            drawTotal(writer, "Delivery Fee",
                    money(order.getDeliveryFee()), labelX, valueX, y);
            y -= 19;

            drawTotal(writer, "Taxes",
                    money(order.getTaxes()), labelX, valueX, y);
            y -= 25;

            // Grand total highlight
            writer.rect(labelX - 10, y - 12,
                    RIGHT - labelX + 10, 38, CHARCOAL);

            writer.text("GRAND TOTAL", labelX, y + 1,
                    BOLD, 11, WHITE);

            writer.rightText(money(order.getTotal()),
                    valueX, y + 1, BOLD, 13, WHITE);

            y -= 45;

            // Payment information
            if (y < 100) {
                writer.newPage();
                y = PAGE_HEIGHT - 75;
            }

            writer.text("PAYMENT DETAILS", LEFT, y,
                    BOLD, 10, CORAL);
            y -= 20;

            writer.text("Payment Method: " + value(order.getPaymentMethod()),
                    LEFT, y, NORMAL, 9, CHARCOAL);
            y -= 17;

            writer.text("Order Status: " +
                            (order.getStatus() == null
                                    ? "N/A"
                                    : order.getStatus().name()),
                    LEFT, y, NORMAL, 9, CHARCOAL);

            // Footer
            writer.footer();

            writer.close();
            document.save(output);

            return output.toByteArray();

        } catch (IOException ex) {
            throw new IllegalStateException(
                    "Could not generate invoice PDF", ex);
        }
    }

    private static void drawTableHeader(
            InvoiceWriter writer, float y) throws IOException {

        writer.rect(LEFT, y - 15, CONTENT_WIDTH, 25, CHARCOAL);

        writer.text("ITEM", LEFT + 9, y - 7,
                BOLD, 8, WHITE);

        writer.rightText("QTY", 405, y - 7,
                BOLD, 8, WHITE);

        writer.rightText("PRICE", 475, y - 7,
                BOLD, 8, WHITE);

        writer.rightText("TOTAL", RIGHT - 9, y - 7,
                BOLD, 8, WHITE);
    }

    private static void drawTotal(
            InvoiceWriter writer,
            String label,
            String amount,
            float labelX,
            float valueX,
            float y) throws IOException {

        writer.text(label, labelX, y,
                NORMAL, 9, MUTED);

        writer.rightText(amount, valueX, y,
                BOLD, 9, CHARCOAL);
    }

    private static String value(String text) {
        return text == null || text.isBlank() ? "N/A" : text;
    }

    private static String money(int amount) {
        return "INR " + amount;
    }

    private static class InvoiceWriter {

        private final PDDocument document;
        private PDPage page;
        private PDPageContentStream stream;

        InvoiceWriter(PDDocument document) throws IOException {
            this.document = document;
            newPage();
        }

        void newPage() throws IOException {
            if (stream != null) {
                stream.close();
            }

            page = new PDPage(PDRectangle.A4);
            document.addPage(page);

            stream = new PDPageContentStream(document, page);

            // Branded strip on additional pages
            rect(0, PAGE_HEIGHT - 35, PAGE_WIDTH, 35, CHARCOAL);
            text("FOODIE", LEFT, PAGE_HEIGHT - 23,
                    BOLD, 12, WHITE);
        }

        void text(
                String value,
                float x,
                float y,
                PDType1Font font,
                float size,
                Color color) throws IOException {

            String safe = value == null ? "" :
                    value.replaceAll("[^\\x20-\\x7E]", "?");

            stream.beginText();
            stream.setFont(font, size);
            stream.setNonStrokingColor(color);
            stream.newLineAtOffset(x, y);
            stream.showText(safe);
            stream.endText();
        }

        void rightText(
                String value,
                float rightX,
                float y,
                PDType1Font font,
                float size,
                Color color) throws IOException {

            String safe = value == null ? "" :
                    value.replaceAll("[^\\x20-\\x7E]", "?");

            float width = font.getStringWidth(safe) / 1000 * size;

            text(safe, rightX - width, y, font, size, color);
        }

        void rect(
                float x,
                float y,
                float width,
                float height,
                Color color) throws IOException {

            stream.setNonStrokingColor(color);
            stream.addRect(x, y, width, height);
            stream.fill();
        }

        void line(
                float x1,
                float y1,
                float x2,
                float y2,
                Color color) throws IOException {

            stream.setStrokingColor(color);
            stream.setLineWidth(0.7f);
            stream.moveTo(x1, y1);
            stream.lineTo(x2, y2);
            stream.stroke();
        }

        void footer() throws IOException {
            line(LEFT, 45, RIGHT, 45, BORDER);

            text("Thank you for ordering with Foodie!",
                    LEFT, 29, BOLD, 9, CORAL);

            text("This is a computer-generated invoice.",
                    LEFT, 16, NORMAL, 7, MUTED);
        }

        void close() throws IOException {
            if (stream != null) {
                stream.close();
                stream = null;
            }
        }
    }
}
