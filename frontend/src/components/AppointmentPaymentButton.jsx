import { useState } from 'react';
import { FiCreditCard } from 'react-icons/fi';
import { api, getApiError } from '../api/client.js';
import { useToast } from '../context/ToastContext.jsx';

let checkoutScriptPromise;

function loadRazorpayCheckout() {
  if (window.Razorpay) return Promise.resolve();
  if (!checkoutScriptPromise) {
    checkoutScriptPromise = new Promise((resolve, reject) => {
      const script = document.createElement('script');
      script.src = 'https://checkout.razorpay.com/v1/checkout.js';
      script.async = true;
      script.onload = () => resolve();
      script.onerror = () => {
        checkoutScriptPromise = null;
        reject(new Error('Could not load Razorpay Checkout. Check your connection and try again.'));
      };
      document.body.appendChild(script);
    });
  }
  return checkoutScriptPromise;
}

export default function AppointmentPaymentButton({ appointmentId }) {
  const [loading, setLoading] = useState(false);
  const [paid, setPaid] = useState(false);
  const [error, setError] = useState('');
  const { notify } = useToast();

  async function beginPayment() {
    setLoading(true);
    setError('');
    try {
      const { data: order } = await api.post(`/appointments/${appointmentId}/payment/order`);
      if (order.status === 'PAID') {
        setPaid(true);
        return;
      }
      await loadRazorpayCheckout();
      const checkout = new window.Razorpay({
        key: order.keyId,
        amount: order.amountPaise,
        currency: order.currency,
        name: 'Hospital Appointment',
        description: 'Appointment payment (test mode)',
        order_id: order.orderId,
        handler: async (payment) => {
          try {
            await api.post(`/appointments/${appointmentId}/payment/verify`, {
              paymentId: payment.razorpay_payment_id,
              orderId: payment.razorpay_order_id,
              signature: payment.razorpay_signature,
            });
            setPaid(true);
            notify('Test payment verified.');
          } catch (failure) {
            setError(getApiError(failure));
          } finally {
            setLoading(false);
          }
        },
        modal: { ondismiss: () => setLoading(false) },
      });
      checkout.on('payment.failed', (failure) => {
        setError(failure.error?.description || 'Razorpay did not complete this payment.');
        setLoading(false);
      });
      checkout.open();
    } catch (failure) {
      setError(failure?.response ? getApiError(failure) : failure.message);
      setLoading(false);
    }
  }

  return <span className="appointment-payment-action">
    {paid ? <span className="payment-complete">Paid</span>
      : <button type="button" className="text-button" onClick={beginPayment} disabled={loading}>
        <FiCreditCard /> {loading ? 'Preparing payment…' : 'Pay online'}
      </button>}
    {error && <span className="video-call-error" role="alert">{error}</span>}
  </span>;
}
