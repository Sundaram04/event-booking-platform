import { useEffect, useRef, useState } from 'react'
import { api } from '../utils/api'

let pendingScript

function loadGoogle() {
  if (window.google?.accounts?.id) return Promise.resolve(window.google.accounts.id)
  if (!pendingScript) {
    pendingScript = new Promise((resolve, reject) => {
      const script = document.createElement('script')
      script.src = 'https://accounts.google.com/gsi/client'
      script.async = true
      script.onload = () => resolve(window.google.accounts.id)
      script.onerror = () => {
        script.remove()
        pendingScript = undefined
        reject(new Error('Google Sign-In could not load. Please try again or use your email and password.'))
      }
      document.head.appendChild(script)
    })
  }
  return pendingScript
}

export default function GoogleSignIn({ onCredential }) {
  const mount = useRef(null)
  const handleCredential = useRef(onCredential)
  const [error, setError] = useState('')

  useEffect(() => { handleCredential.current = onCredential }, [onCredential])

  useEffect(() => {
    const controller = new AbortController()
    api.googleConfig(controller.signal).then(async ({ clientId, nonce }) => {
      if (!clientId) return
      const google = await loadGoogle()
      if (controller.signal.aborted || !mount.current) return
      google.initialize({
        client_id: clientId,
        nonce,
        callback: (response) => {
          if (!controller.signal.aborted && response.credential) void handleCredential.current(response.credential)
        },
      })
      google.renderButton(mount.current, { theme: 'outline', text: 'signin_with', size: 'large', type: 'standard' })
    }).catch((problem) => {
      if (!controller.signal.aborted && problem.status !== 404) setError(problem.message)
    })
    return () => controller.abort()
  }, [])

  return <><div className="google-signin" ref={mount} />{error && <p className="form-error" role="alert">{error}</p>}</>
}
