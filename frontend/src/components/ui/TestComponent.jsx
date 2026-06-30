import React from 'react'   

const TestComponent = () => {
  return (
    <div>TestComponent</div>
  )
}

export default function MultiTestComponent() {
    return (
        <div>
            <TestComponent />
            <TestComponent />
        </div>
    )
}