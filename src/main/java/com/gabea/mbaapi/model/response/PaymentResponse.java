package com.gabea.mbaapi.model.response;

import com.gabea.mbaapi.model.entities.Payment;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class PaymentResponse extends Response {

    private List<Payment> data;

    public PaymentResponse(int code, String msg, List<Payment> data) {
        super(code, msg);
        this.data = data;
    }

    public static PaymentResponse success(List<Payment> data) {
        return new PaymentResponse(200, "SUCCESSFUL", data);
    }

    public static PaymentResponse successResponseForSinglePayment(Payment Payment) {
        List<Payment> data = new ArrayList<>();
        data.add(Payment);
        return new PaymentResponse(200, "SUCCESSFUL", data);
    }

    public static PaymentResponse personalizedResponseForSinglePayment(Payment Payment, int code, String msg) {
        List<Payment> data = new ArrayList<>();
        data.add(Payment);
        return new PaymentResponse(code, msg, data);
    }

    public static PaymentResponse personalizedResponse(List<Payment> data, int code, String msg) {
        return new PaymentResponse(code, msg, data);
    }

}
