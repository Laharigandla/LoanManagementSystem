import "../styles/featureContainerLeft.css"

const FeatureContainerLeft = ({title,description,imgSrc, imgAlt}) =>{
    return(
        <div className="feature-container">
            <div className="image-container">
                    <img src={imgSrc} alt={imgAlt} className="icon-class"/>
            </div>
            <div className="text-container-end">
                <h2>{title}</h2>
                <p>{description}</p>
                </div>
        </div>
    );
}

export default FeatureContainerLeft;