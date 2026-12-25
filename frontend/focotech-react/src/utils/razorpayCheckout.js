const SCRIPT_URL = 'https://checkout.razorpay.com/v1/checkout.js';
let loading = null;

function loadRazorpay() {
  if (window.Razorpay) return Promise.resolve(window.Razorpay);
  if (!loading) {
    loading = new Promise((resolve, reject) => {
      const script = document.createElement('script');
      const fail = () => {
        loading = null;
        script.remove();
        reject(new Error('Razorpay Checkout could not be loaded. Check your connection and try again.'));
      };
      script.src = SCRIPT_URL;
      script.async = true;
      script.onload = () => (window.Razorpay ? resolve(window.Razorpay) : fail());
      script.onerror = fail;
      document.head.appendChild(script);
    });
  }
  return loading;
}

/** Resolves with Razorpay's signed payment result, or null when the customer closes the window. */
export async function openRazorpayCheckout(order, timeoutSeconds) {
  const Razorpay = await loadRazorpay();
  return new Promise((resolve) => {
    new Razorpay({
      key: order.keyId,
      order_id: order.orderId,
      amount: order.amountInPaise,
      currency: order.currency,
      name: 'Focotech',
      description: order.courseTitle,
      prefill: { name: order.studentName, email: order.studentEmail },
      timeout: timeoutSeconds,
      theme: { color: '#c2410c' },
      handler: resolve,
      modal: { ondismiss: () => resolve(null) },
    }).open();
  });
}
