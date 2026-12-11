package com.ecommerce.shop;

import com.ecommerce.shop.service.PaymentSignatureUtil;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import java.util.UUID;
import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(properties={
    "spring.datasource.url=jdbc:h2:mem:shoptest;MODE=MySQL;DB_CLOSE_DELAY=-1",
    "spring.datasource.username=sa","spring.datasource.password=",
    "spring.datasource.driver-class-name=org.h2.Driver",
    "spring.jpa.hibernate.ddl-auto=create-drop",
    "spring.jpa.database-platform=org.hibernate.dialect.H2Dialect",
    "spring.flyway.enabled=false",
    "JWT_SECRET=integration-test-jwt-secret-long-enough-for-hs256",
    "app.razorpay.webhook-secret=test-webhook-secret-123",
    "SPRING_DATASOURCE_PASSWORD=",
    "ADMIN_EMAIL=admin@test.local","ADMIN_PASSWORD=Admin-Test-Pass-123!","ADMIN_NAME=Test Admin"
})
@AutoConfigureMockMvc
class CommerceFlowTest {
    @Autowired MockMvc mvc;

    @Test void publicCatalogAndProtectedCart() throws Exception {
        mvc.perform(get("/api/products")).andExpect(status().isOk()).andExpect(jsonPath("$.content",hasSize(greaterThan(0))));
        mvc.perform(get("/api/cart")).andExpect(status().isUnauthorized());
    }

    @Test void checkoutSuccessIsIdempotentAndOrderIsPrivate() throws Exception {
        String customer=register("buyer-"+UUID.randomUUID()+"@test.local");
        String address=addAddress(customer);
        MvcResult listing=mvc.perform(get("/api/products").param("size","1")).andExpect(status().isOk()).andReturn();
        String productId=string(listing,"$.content[0].id");int originalStock=number(listing,"$.content[0].stock");
        mvc.perform(post("/api/cart/items").header("Authorization","Bearer "+customer).contentType(MediaType.APPLICATION_JSON).content("{\"productId\":\""+productId+"\",\"quantity\":1}"))
            .andExpect(status().isCreated()).andExpect(jsonPath("$.items[0].unitPrice",notNullValue()));
        String key="checkout-"+UUID.randomUUID();
        MvcResult created=mvc.perform(post("/api/orders/checkout").header("Authorization","Bearer "+customer).header("Idempotency-Key",key).contentType(MediaType.APPLICATION_JSON).content("{\"addressId\":\""+address+"\"}"))
            .andExpect(status().isCreated()).andExpect(jsonPath("$.status").value("PENDING")).andExpect(jsonPath("$.paymentStatus").value("PENDING")).andReturn();
        String orderId=string(created,"$.id"),paymentId=string(created,"$.paymentId");
        MvcResult retry=mvc.perform(post("/api/orders/checkout").header("Authorization","Bearer "+customer).header("Idempotency-Key",key).contentType(MediaType.APPLICATION_JSON).content("{\"addressId\":\""+address+"\"}")).andExpect(status().isCreated()).andReturn();
        assertEquals(orderId,string(retry,"$.id"));assertEquals(paymentId,string(retry,"$.paymentId"));

        mvc.perform(post("/api/payments/"+paymentId+"/mock-process").header("Authorization","Bearer "+customer).contentType(MediaType.APPLICATION_JSON).content("{\"outcome\":\"SUCCESS\"}"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("SUCCESS"));
        mvc.perform(post("/api/payments/"+paymentId+"/mock-process").header("Authorization","Bearer "+customer).contentType(MediaType.APPLICATION_JSON).content("{\"outcome\":\"SUCCESS\"}"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("SUCCESS"));
        mvc.perform(get("/api/products/"+productId)).andExpect(status().isOk()).andExpect(jsonPath("$.stock").value(originalStock-1));
        mvc.perform(get("/api/orders/"+orderId).header("Authorization","Bearer "+customer)).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("CONFIRMED"));

        String other=register("other-"+UUID.randomUUID()+"@test.local");
        mvc.perform(get("/api/orders/"+orderId).header("Authorization","Bearer "+other)).andExpect(status().isNotFound());
        mvc.perform(get("/api/payments/"+paymentId).header("Authorization","Bearer "+other)).andExpect(status().isNotFound());
        mvc.perform(get("/api/cart").header("Authorization","Bearer "+customer)).andExpect(status().isOk()).andExpect(jsonPath("$.items",hasSize(0)));
        mvc.perform(patch("/api/orders/"+orderId+"/cancel").header("Authorization","Bearer "+customer))
            .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("CANCELLED")).andExpect(jsonPath("$.paymentStatus").value("REFUNDED"));
        mvc.perform(get("/api/products/"+productId)).andExpect(status().isOk()).andExpect(jsonPath("$.stock").value(originalStock));
    }

    @Test void failedPaymentRestoresReservedInventoryAndCanBeRetriedOnlyWithNewCheckout() throws Exception {
        String customer=register("failure-"+UUID.randomUUID()+"@test.local");String address=addAddress(customer);
        MvcResult listing=mvc.perform(get("/api/products").param("size","1")).andReturn();String productId=string(listing,"$.content[0].id");int originalStock=number(listing,"$.content[0].stock");
        addToCart(customer,productId);
        MvcResult checkout=checkout(customer,address,"failed-"+UUID.randomUUID());String paymentId=string(checkout,"$.paymentId");
        mvc.perform(post("/api/payments/"+paymentId+"/mock-process").header("Authorization","Bearer "+customer).contentType(MediaType.APPLICATION_JSON).content("{\"outcome\":\"FAILED\"}"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("FAILED"));
        mvc.perform(post("/api/payments/"+paymentId+"/mock-process").header("Authorization","Bearer "+customer).contentType(MediaType.APPLICATION_JSON).content("{\"outcome\":\"FAILED\"}"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("FAILED"));
        mvc.perform(get("/api/products/"+productId)).andExpect(status().isOk()).andExpect(jsonPath("$.stock").value(originalStock));
        mvc.perform(get("/api/orders").header("Authorization","Bearer "+customer)).andExpect(status().isOk()).andExpect(jsonPath("$[0].status").value("CANCELLED"));
    }

    @Test void customerCannotUseAdminCatalogMutations() throws Exception {
        String customer=register("role-"+UUID.randomUUID()+"@test.local");
        mvc.perform(post("/api/categories").header("Authorization","Bearer "+customer).contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"Nope\"}"))
            .andExpect(status().isForbidden());
        mvc.perform(get("/api/admin/dashboard").header("Authorization","Bearer "+customer)).andExpect(status().isForbidden());
        MvcResult admin=mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content("{\"email\":\"admin@test.local\",\"password\":\"Admin-Test-Pass-123!\"}"))
            .andExpect(status().isOk()).andReturn();
        mvc.perform(get("/api/admin/dashboard").header("Authorization","Bearer "+string(admin,"$.token"))).andExpect(status().isOk());
    }

    @Test void gatewayOrderAuthorizeAndHmacVerifyFlow() throws Exception {
        String customer=register("gw-"+UUID.randomUUID()+"@test.local");String address=addAddress(customer);
        MvcResult listing=mvc.perform(get("/api/products").param("size","1")).andReturn();String productId=string(listing,"$.content[0].id");
        addToCart(customer,productId);
        MvcResult checkout=checkout(customer,address,"gw-"+UUID.randomUUID());
        String orderId=string(checkout,"$.id"),paymentId=string(checkout,"$.paymentId");

        MvcResult gwOrder=mvc.perform(post("/api/payments/"+paymentId+"/gateway-order").header("Authorization","Bearer "+customer).contentType(MediaType.APPLICATION_JSON).content("{\"method\":\"UPI\"}"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.gatewayOrderId",startsWith("order_sbx_"))).andReturn();
        String gatewayOrderId=string(gwOrder,"$.gatewayOrderId");

        mvc.perform(post("/api/payments/"+paymentId+"/verify").header("Authorization","Bearer "+customer).contentType(MediaType.APPLICATION_JSON)
            .content("{\"gatewayOrderId\":\""+gatewayOrderId+"\",\"gatewayPaymentId\":\"pay_fake_123\",\"gatewaySignature\":\"bad-signature\",\"method\":\"UPI\"}"))
            .andExpect(status().isBadRequest());

        MvcResult auth=mvc.perform(post("/api/payments/"+paymentId+"/sandbox-authorize").header("Authorization","Bearer "+customer).contentType(MediaType.APPLICATION_JSON)
            .content("{\"outcome\":\"SUCCESS\",\"method\":\"UPI\",\"detail\":\"tejasbv@okicici\"}"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.gatewaySignature",not(emptyOrNullString()))).andReturn();

        mvc.perform(post("/api/payments/"+paymentId+"/verify").header("Authorization","Bearer "+customer).contentType(MediaType.APPLICATION_JSON)
            .content("{\"gatewayOrderId\":\""+string(auth,"$.gatewayOrderId")+"\",\"gatewayPaymentId\":\""+string(auth,"$.gatewayPaymentId")+"\",\"gatewaySignature\":\""+string(auth,"$.gatewaySignature")+"\",\"method\":\"UPI\"}"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("SUCCESS")).andExpect(jsonPath("$.method").value("UPI"));

        mvc.perform(get("/api/orders/"+orderId).header("Authorization","Bearer "+customer)).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("CONFIRMED"));
        mvc.perform(get("/api/cart").header("Authorization","Bearer "+customer)).andExpect(status().isOk()).andExpect(jsonPath("$.items",hasSize(0)));
    }

    @Test void signedRazorpayWebhookConfirmsOrderAndRejectsInvalidSignature() throws Exception {
        String customer=register("wh-"+UUID.randomUUID()+"@test.local");String address=addAddress(customer);
        MvcResult listing=mvc.perform(get("/api/products").param("size","1")).andReturn();String productId=string(listing,"$.content[0].id");
        addToCart(customer,productId);
        MvcResult checkout=checkout(customer,address,"wh-"+UUID.randomUUID());
        String orderId=string(checkout,"$.id"),paymentId=string(checkout,"$.paymentId");

        MvcResult gwOrder=mvc.perform(post("/api/payments/"+paymentId+"/gateway-order").header("Authorization","Bearer "+customer).contentType(MediaType.APPLICATION_JSON).content("{\"method\":\"CARD\"}"))
            .andExpect(status().isOk()).andReturn();
        String gatewayOrderId=string(gwOrder,"$.gatewayOrderId");
        String payload="{\"event\":\"payment.captured\",\"payload\":{\"payment\":{\"entity\":{\"id\":\"pay_wh_999\",\"order_id\":\""+gatewayOrderId+"\",\"method\":\"card\"}}}}";

        mvc.perform(post("/api/payments/webhook/razorpay").header("X-Razorpay-Signature","invalid").contentType(MediaType.APPLICATION_JSON).content(payload))
            .andExpect(status().isUnauthorized());

        String validSig=PaymentSignatureUtil.hmacSha256Hex(payload,"test-webhook-secret-123");
        mvc.perform(post("/api/payments/webhook/razorpay").header("X-Razorpay-Signature",validSig).contentType(MediaType.APPLICATION_JSON).content(payload))
            .andExpect(status().isOk());

        mvc.perform(get("/api/orders/"+orderId).header("Authorization","Bearer "+customer)).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("CONFIRMED")).andExpect(jsonPath("$.paymentStatus").value("SUCCESS"));
    }

    private String register(String email) throws Exception {
        MvcResult result=mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"Test Customer\",\"email\":\""+email+"\",\"password\":\"Test-Password-123!\"}"))
            .andExpect(status().isCreated()).andExpect(jsonPath("$.user.role").value("CUSTOMER")).andReturn();
        return string(result,"$.token");
    }
    private String addAddress(String token) throws Exception {
        MvcResult result=mvc.perform(post("/api/addresses").header("Authorization","Bearer "+token).contentType(MediaType.APPLICATION_JSON)
            .content("{\"recipient\":\"Test Customer\",\"line1\":\"12 Garden Lane\",\"city\":\"Pune\",\"state\":\"Maharashtra\",\"postalCode\":\"411001\",\"country\":\"India\"}"))
            .andExpect(status().isCreated()).andReturn();return string(result,"$.id");
    }
    private void addToCart(String token,String productId) throws Exception {mvc.perform(post("/api/cart/items").header("Authorization","Bearer "+token).contentType(MediaType.APPLICATION_JSON).content("{\"productId\":\""+productId+"\",\"quantity\":1}")).andExpect(status().isCreated());}
    private MvcResult checkout(String token,String address,String key) throws Exception {return mvc.perform(post("/api/orders/checkout").header("Authorization","Bearer "+token).header("Idempotency-Key",key).contentType(MediaType.APPLICATION_JSON).content("{\"addressId\":\""+address+"\"}")).andExpect(status().isCreated()).andReturn();}
    private String string(MvcResult r,String expression)throws Exception{return com.jayway.jsonpath.JsonPath.read(r.getResponse().getContentAsString(),expression);}
    private int number(MvcResult r,String expression)throws Exception{return com.jayway.jsonpath.JsonPath.read(r.getResponse().getContentAsString(),expression);}
}
